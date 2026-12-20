package com.ngocstore.media;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Date;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MediaServiceTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    private String mintToken(String username, String role, long userId) {
        return Jwts.builder()
                .subject(username)
                .claim("role", role)
                .claim("userId", userId)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600_000))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret)), Jwts.SIG.HS256)
                .compact();
    }

    @Test
    void enforcesStatelessJwtRolesValidatesExtensionsAndServesUploads() throws Exception {
        MockMultipartFile htmlFile = new MockMultipartFile("file", "xss.html", "text/html", "<script>1</script>".getBytes());
        MockMultipartFile jpgFile = new MockMultipartFile("file", "ngoc.jpg", "image/jpeg", new byte[]{10, 20, 30, 40});
        MockMultipartFile mp4File = new MockMultipartFile("file", "soi.mp4", "video/mp4", new byte[]{1, 2, 3, 4});

        // 1. Health endpoint is public
        mockMvc.perform(get("/api/files/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("media-service"))
                .andExpect(jsonPath("$.status").value("UP"));

        // 2. Anonymous upload blocked (403)
        mockMvc.perform(multipart("/api/files/upload").file(jpgFile))
                .andExpect(status().isForbidden());

        // 3. BUYER role blocked (403)
        String buyerJwt = mintToken("buyer1", "BUYER", 4L);
        mockMvc.perform(multipart("/api/files/upload")
                        .file(jpgFile)
                        .header("Authorization", "Bearer " + buyerJwt))
                .andExpect(status().isForbidden());

        // 4. SALER uploading .html blocked (400)
        String salerJwt = mintToken("saler1", "SALER", 2L);
        mockMvc.perform(multipart("/api/files/upload")
                        .file(htmlFile)
                        .header("Authorization", "Bearer " + salerJwt))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("không được hỗ trợ")));

        // 5. SALER uploading valid image succeeds and GET /uploads/<file> streams exact bytes
        MvcResult uploadRes = mockMvc.perform(multipart("/api/files/upload")
                        .file(jpgFile)
                        .header("Authorization", "Bearer " + salerJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mediaType").value("IMAGE"))
                .andExpect(jsonPath("$.servedBy").value("media-service"))
                .andReturn();

        JsonNode json = objectMapper.readTree(uploadRes.getResponse().getContentAsString());
        String uploadedUrl = json.get("url").asText();

        mockMvc.perform(get(uploadedUrl))
                .andExpect(status().isOk())
                .andExpect(content().bytes(new byte[]{10, 20, 30, 40}));

        // 6. SALER uploading video succeeds
        mockMvc.perform(multipart("/api/files/upload")
                        .file(mp4File)
                        .header("Authorization", "Bearer " + salerJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mediaType").value("VIDEO"));
    }
}

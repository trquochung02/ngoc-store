/**
 * Single source of truth for Jade Bangle Shapes (Dáng Bản Vòng) across the entire frontend.
 * Handles standardized codes (BAN_HE, BAN_DUA, BAN_QUY_PHI, BAN_TRON, CHOT_VONG, KHAC)
 * and remains backward-compatible with legacy Vietnamese strings.
 */

export const BANGLE_TYPES = [
  {
    code: 'BAN_HE',
    label: 'Bản Hẹ',
    description: 'Lòng phẳng, mặt ngoài vồng nhẹ, thanh mảnh ôm tay',
    badgeClass: 'bg-[#EEF5F1] text-[#0F3D2E] border-[#C6DDD0]',
    pillClass: 'bg-[#EEF5F1] text-[#0F3D2E] border-[#C6DDD0]',
  },
  {
    code: 'BAN_DUA',
    label: 'Bản Đũa',
    description: 'Tròn đều hình trụ nhỏ gọn, cổ điển dễ phối đồ',
    badgeClass: 'bg-[#EFF3F8] text-[#284B6E] border-[#CBD8E6]',
    pillClass: 'bg-[#EFF3F8] text-[#284B6E] border-[#CBD8E6]',
  },
  {
    code: 'BAN_QUY_PHI',
    label: 'Bản Quý Phi',
    description: 'Dáng bầu dục (ovan) ôm cổ tay thanh tú, không xoay lắc',
    badgeClass: 'bg-[#F8F0F4] text-[#7A3555] border-[#E4CBD8]',
    pillClass: 'bg-[#F8F0F4] text-[#7A3555] border-[#E4CBD8]',
  },
  {
    code: 'BAN_TRON',
    label: 'Bản Tròn',
    description: 'Tròn đầy đặn truyền thống, vượng khí viên mãn',
    badgeClass: 'bg-[#EDF5F4] text-[#14534B] border-[#C2DCD8]',
    pillClass: 'bg-[#EDF5F4] text-[#14534B] border-[#C2DCD8]',
  },
  {
    code: 'CHOT_VONG',
    label: 'Chột Vòng / Lõi Ngọc',
    description: 'Lõi khối tròn rút từ tâm tiện vòng, tụ tinh hoa ngọc',
    badgeClass: 'bg-[#F9F3E5] text-[#8C621D] border-[#E5D2AE]',
    pillClass: 'bg-[#F9F3E5] text-[#8C621D] border-[#E5D2AE]',
  },
  {
    code: 'KHAC',
    label: 'Khác (Mặt dây, Nhẫn, Hạt)',
    description: 'Mặt dây chuyền, nhẫn ngọc, chuỗi hạt phong thủy',
    badgeClass: 'bg-[#F2EFEA] text-[#525954] border-[#DCD5C9]',
    pillClass: 'bg-[#F2EFEA] text-[#525954] border-[#DCD5C9]',
  },
];

export function normalizeBangleCode(raw) {
  if (!raw) return '';
  const upper = String(raw).trim().toUpperCase();
  const exact = BANGLE_TYPES.find((b) => b.code === upper);
  if (exact) return exact.code;

  const lower = String(raw).toLowerCase();
  if (lower.includes('quý phi') || lower.includes('quy phi')) return 'BAN_QUY_PHI';
  if (lower.includes('đũa') || lower.includes('dua')) return 'BAN_DUA';
  if (lower.includes('hẹ') || lower.includes('he')) return 'BAN_HE';
  if (lower.includes('tròn') || lower.includes('tron')) return 'BAN_TRON';
  if (lower.includes('chột') || lower.includes('chot') || lower.includes('lõi')) return 'CHOT_VONG';
  return 'KHAC';
}

export function getBangleTypeInfo(raw) {
  if (!raw) return null;
  const code = normalizeBangleCode(raw);
  return BANGLE_TYPES.find((b) => b.code === code) || {
    code: raw,
    label: raw,
    description: '',
    badgeClass: 'bg-emerald-950/80 text-emerald-300 border-emerald-800/40',
    pillClass: 'bg-emerald-900/60 text-emerald-300 border-emerald-700/50',
  };
}

export function getBangleLabel(raw) {
  const info = getBangleTypeInfo(raw);
  return info ? info.label : '';
}

export function getBangleBadgeClass(raw) {
  const info = getBangleTypeInfo(raw);
  return info ? info.badgeClass : 'bg-emerald-950/80 text-emerald-300 border-emerald-800/40';
}

/** 国家/地区显示名称覆盖（保留业务约定，不直接使用 i18n 默认译名） */
export const countryLabelOverrides = {
  CN: {
    labelZh: '中国大陆',
    labelEn: 'China Mainland',
    keywords: ['CN', '中国大陆', 'China Mainland', '中国', 'China']
  },
  HK: {
    labelZh: '中国香港',
    labelEn: 'Hong Kong',
    keywords: ['HK', '中国香港', 'Hong Kong', '香港']
  },
  MO: {
    labelZh: '中国澳门',
    labelEn: 'Macao',
    keywords: ['MO', '中国澳门', 'Macao', '澳门']
  },
  TW: {
    labelZh: '中国台湾',
    labelEn: 'Taiwan',
    keywords: ['TW', '中国台湾', 'Taiwan', '台湾']
  }
}

/** 不使用 iso-3166-2 自动生成分区的国家（数据过时或已有完整手工数据） */
export const skipAutoSubdivision = new Set([
  'CN', 'HK', 'MO', 'TW',
  'US', 'JP', 'KR', 'IN', 'MY', 'TH', 'VN', 'PH', 'ID', 'GB', 'TR', 'SG'
])

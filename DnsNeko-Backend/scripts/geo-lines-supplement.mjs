/** Supplemental geo line data: continents + country subdivisions to merge into catalog */

export const continents = [
  { value: 'continent:AF', labelZh: '非洲', labelEn: 'Africa', keywords: ['Africa', '非洲', 'AF'] },
  { value: 'continent:AN', labelZh: '南极洲', labelEn: 'Antarctica', keywords: ['Antarctica', '南极洲', 'AN'] },
  { value: 'continent:AS', labelZh: '亚洲', labelEn: 'Asia', keywords: ['Asia', '亚洲', 'AS'] },
  { value: 'continent:EU', labelZh: '欧洲', labelEn: 'Europe', keywords: ['Europe', '欧洲', 'EU'] },
  { value: 'continent:NA', labelZh: '北美洲', labelEn: 'North America', keywords: ['North America', '北美洲', 'NA'] },
  { value: 'continent:OC', labelZh: '大洋洲', labelEn: 'Oceania', keywords: ['Oceania', '大洋洲', 'OC'] },
  { value: 'continent:SA', labelZh: '南美洲', labelEn: 'South America', keywords: ['South America', '南美洲', 'SA'] }
]

const region = (cc, code, labelZh, labelEn, extraKeywords = []) => ({
  value: `region:${cc}-${code}`,
  labelZh,
  labelEn,
  keywords: [labelZh, labelEn, code, cc, ...extraKeywords]
})

/** Additional subdivisions keyed by country code (merged with existing, deduped by value) */
export const countrySubregionSupplement = {
  TW: [
    region('TW', 'TPE', '台北', 'Taipei'),
    region('TW', 'KHH', '高雄', 'Kaohsiung'),
    region('TW', 'TXG', '台中', 'Taichung'),
    region('TW', 'TNN', '台南', 'Tainan'),
    region('TW', 'TAO', '桃园', 'Taoyuan'),
    region('TW', 'HSZ', '新竹', 'Hsinchu'),
    region('TW', 'ILA', '宜兰', 'Yilan'),
    region('TW', 'HUA', '花莲', 'Hualien'),
    region('TW', 'TTT', '台东', 'Taitung'),
    region('TW', 'PIF', '屏东', 'Pingtung'),
    region('TW', 'CYI', '嘉义', 'Chiayi'),
    region('TW', 'MIA', '苗栗', 'Miaoli'),
    region('TW', 'CHA', '彰化', 'Changhua'),
    region('TW', 'NAN', '南投', 'Nantou'),
    region('TW', 'YUN', '云林', 'Yunlin'),
    region('TW', 'PEN', '澎湖', 'Penghu'),
    region('TW', 'KIN', '金门', 'Kinmen'),
    region('TW', 'LIE', '连江', 'Lienchiang')
  ],
  US: [
    region('US', 'AL', '亚拉巴马', 'Alabama'),
    region('US', 'AK', '阿拉斯加', 'Alaska'),
    region('US', 'AR', '阿肯色', 'Arkansas'),
    region('US', 'CT', '康涅狄格', 'Connecticut'),
    region('US', 'DE', '特拉华', 'Delaware'),
    region('US', 'DC', '华盛顿特区', 'District of Columbia'),
    region('US', 'HI', '夏威夷', 'Hawaii'),
    region('US', 'ID', '爱达荷', 'Idaho'),
    region('US', 'IA', '艾奥瓦', 'Iowa'),
    region('US', 'KS', '堪萨斯', 'Kansas'),
    region('US', 'KY', '肯塔基', 'Kentucky'),
    region('US', 'LA', '路易斯安那', 'Louisiana'),
    region('US', 'ME', '缅因', 'Maine'),
    region('US', 'MS', '密西西比', 'Mississippi'),
    region('US', 'MT', '蒙大拿', 'Montana'),
    region('US', 'NE', '内布拉斯加', 'Nebraska'),
    region('US', 'NV', '内华达', 'Nevada'),
    region('US', 'NH', '新罕布什尔', 'New Hampshire'),
    region('US', 'NM', '新墨西哥', 'New Mexico'),
    region('US', 'ND', '北达科他', 'North Dakota'),
    region('US', 'OK', '俄克拉荷马', 'Oklahoma'),
    region('US', 'RI', '罗德岛', 'Rhode Island'),
    region('US', 'SC', '南卡罗来纳', 'South Carolina'),
    region('US', 'SD', '南达科他', 'South Dakota'),
    region('US', 'TN', '田纳西', 'Tennessee'),
    region('US', 'UT', '犹他', 'Utah'),
    region('US', 'VT', '佛蒙特', 'Vermont'),
    region('US', 'WV', '西弗吉尼亚', 'West Virginia'),
    region('US', 'WI', '威斯康星', 'Wisconsin'),
    region('US', 'WY', '怀俄明', 'Wyoming'),
    region('US', 'IN', '印第安纳', 'Indiana')
  ],
  JP: [
    region('JP', '01', '北海道', 'Hokkaido'),
    region('JP', '02', '青森', 'Aomori'),
    region('JP', '03', '岩手', 'Iwate'),
    region('JP', '04', '宫城', 'Miyagi'),
    region('JP', '05', '秋田', 'Akita'),
    region('JP', '06', '山形', 'Yamagata'),
    region('JP', '07', '福岛', 'Fukushima'),
    region('JP', '08', '茨城', 'Ibaraki'),
    region('JP', '09', '栃木', 'Tochigi'),
    region('JP', '10', '群马', 'Gunma'),
    region('JP', '11', '埼玉', 'Saitama'),
    region('JP', '12', '千叶', 'Chiba'),
    region('JP', '13', '东京', 'Tokyo'),
    region('JP', '14', '神奈川', 'Kanagawa'),
    region('JP', '15', '新潟', 'Niigata'),
    region('JP', '16', '富山', 'Toyama'),
    region('JP', '17', '石川', 'Ishikawa'),
    region('JP', '18', '福井', 'Fukui'),
    region('JP', '19', '山梨', 'Yamanashi'),
    region('JP', '20', '长野', 'Nagano'),
    region('JP', '21', '岐阜', 'Gifu'),
    region('JP', '22', '静冈', 'Shizuoka'),
    region('JP', '23', '爱知', 'Aichi'),
    region('JP', '24', '三重', 'Mie'),
    region('JP', '25', '滋贺', 'Shiga'),
    region('JP', '26', '京都', 'Kyoto'),
    region('JP', '27', '大阪', 'Osaka'),
    region('JP', '28', '兵库', 'Hyogo'),
    region('JP', '29', '奈良', 'Nara'),
    region('JP', '30', '和歌山', 'Wakayama'),
    region('JP', '31', '鸟取', 'Tottori'),
    region('JP', '32', '岛根', 'Shimane'),
    region('JP', '33', '冈山', 'Okayama'),
    region('JP', '34', '广岛', 'Hiroshima'),
    region('JP', '35', '山口', 'Yamaguchi'),
    region('JP', '36', '德岛', 'Tokushima'),
    region('JP', '37', '香川', 'Kagawa'),
    region('JP', '38', '爱媛', 'Ehime'),
    region('JP', '39', '高知', 'Kochi'),
    region('JP', '40', '福冈', 'Fukuoka'),
    region('JP', '41', '佐贺', 'Saga'),
    region('JP', '42', '长崎', 'Nagasaki'),
    region('JP', '43', '熊本', 'Kumamoto'),
    region('JP', '44', '大分', 'Oita'),
    region('JP', '45', '宫崎', 'Miyazaki'),
    region('JP', '46', '鹿儿岛', 'Kagoshima'),
    region('JP', '47', '冲绳', 'Okinawa')
  ],
  KR: [
    region('KR', '11', '首尔', 'Seoul'),
    region('KR', '26', '釜山', 'Busan'),
    region('KR', '27', '大邱', 'Daegu'),
    region('KR', '28', '仁川', 'Incheon'),
    region('KR', '29', '光州', 'Gwangju'),
    region('KR', '30', '大田', 'Daejeon'),
    region('KR', '31', '蔚山', 'Ulsan'),
    region('KR', '41', '京畿', 'Gyeonggi'),
    region('KR', '42', '江原', 'Gangwon'),
    region('KR', '43', '忠北', 'North Chungcheong'),
    region('KR', '44', '忠南', 'South Chungcheong'),
    region('KR', '45', '全北', 'North Jeolla'),
    region('KR', '46', '全南', 'South Jeolla'),
    region('KR', '47', '庆北', 'North Gyeongsang'),
    region('KR', '48', '庆南', 'South Gyeongsang'),
    region('KR', '49', '济州', 'Jeju'),
    region('KR', '50', '世宗', 'Sejong')
  ],
  IN: [
    region('IN', 'AP', '安得拉', 'Andhra Pradesh'),
    region('IN', 'AR', '阿鲁纳恰尔', 'Arunachal Pradesh'),
    region('IN', 'AS', '阿萨姆', 'Assam'),
    region('IN', 'BR', '比哈尔', 'Bihar'),
    region('IN', 'CT', '恰蒂斯加尔', 'Chhattisgarh'),
    region('IN', 'GA', '果阿', 'Goa'),
    region('IN', 'GJ', '古吉拉特', 'Gujarat'),
    region('IN', 'HR', '哈里亚纳', 'Haryana'),
    region('IN', 'HP', '喜马偕尔', 'Himachal Pradesh'),
    region('IN', 'JH', '贾坎德', 'Jharkhand'),
    region('IN', 'KA', '卡纳塔克', 'Karnataka'),
    region('IN', 'KL', '喀拉拉', 'Kerala'),
    region('IN', 'MP', '中央', 'Madhya Pradesh'),
    region('IN', 'MH', '马哈拉施特拉', 'Maharashtra'),
    region('IN', 'MN', '曼尼普尔', 'Manipur'),
    region('IN', 'ML', '梅加拉亚', 'Meghalaya'),
    region('IN', 'MZ', '米佐拉姆', 'Mizoram'),
    region('IN', 'NL', '那加兰', 'Nagaland'),
    region('IN', 'OR', '奥里萨', 'Odisha'),
    region('IN', 'PB', '旁遮普', 'Punjab'),
    region('IN', 'RJ', '拉贾斯坦', 'Rajasthan'),
    region('IN', 'SK', '锡金', 'Sikkim'),
    region('IN', 'TN', '泰米尔纳德', 'Tamil Nadu'),
    region('IN', 'TG', '特伦甘纳', 'Telangana'),
    region('IN', 'TR', '特里普拉', 'Tripura'),
    region('IN', 'UP', '北方', 'Uttar Pradesh'),
    region('IN', 'UT', '北阿坎德', 'Uttarakhand'),
    region('IN', 'WB', '西孟加拉', 'West Bengal')
  ],
  MY: [
    region('MY', '01', '柔佛', 'Johor'),
    region('MY', '02', '吉打', 'Kedah'),
    region('MY', '03', '吉兰丹', 'Kelantan'),
    region('MY', '04', '马六甲', 'Malacca'),
    region('MY', '05', '森美兰', 'Negeri Sembilan'),
    region('MY', '06', '彭亨', 'Pahang'),
    region('MY', '07', '槟城', 'Penang'),
    region('MY', '08', '霹雳', 'Perak'),
    region('MY', '09', '玻璃市', 'Perlis'),
    region('MY', '10', '雪兰莪', 'Selangor'),
    region('MY', '11', '登嘉楼', 'Terengganu'),
    region('MY', '12', '沙巴', 'Sabah'),
    region('MY', '13', '砂拉越', 'Sarawak'),
    region('MY', '14', '吉隆坡', 'Kuala Lumpur'),
    region('MY', '15', '纳闽', 'Labuan'),
    region('MY', '16', '布城', 'Putrajaya')
  ],
  TH: [
    region('TH', '10', '曼谷', 'Bangkok'),
    region('TH', '50', '清迈', 'Chiang Mai'),
    region('TH', '83', '普吉', 'Phuket'),
    region('TH', '20', '春武里', 'Chon Buri'),
    region('TH', '90', '宋卡', 'Songkhla'),
    region('TH', '40', '孔敬', 'Khon Kaen'),
    region('TH', '30', '呵叻', 'Nakhon Ratchasima')
  ],
  VN: [
    region('VN', 'HN', '河内', 'Hanoi'),
    region('VN', 'SG', '胡志明', 'Ho Chi Minh City'),
    region('VN', 'DN', '岘港', 'Da Nang'),
    region('VN', 'HP', '海防', 'Hai Phong'),
    region('VN', 'CT', '芹苴', 'Can Tho'),
    region('VN', 'BD', '平阳', 'Binh Duong')
  ],
  PH: [
    region('PH', '00', '马尼拉', 'Metro Manila'),
    region('PH', '07', '宿务', 'Central Visayas'),
    region('PH', '11', '达沃', 'Davao Region'),
    region('PH', '03', '中吕宋', 'Central Luzon'),
    region('PH', '06', '西米沙鄢', 'Western Visayas')
  ],
  ID: [
    region('ID', 'JK', '雅加达', 'Jakarta'),
    region('ID', 'JB', '西爪哇', 'West Java'),
    region('ID', 'JT', '中爪哇', 'Central Java'),
    region('ID', 'JI', '东爪哇', 'East Java'),
    region('ID', 'BA', '巴厘', 'Bali'),
    region('ID', 'SU', '北苏门答腊', 'North Sumatra'),
    region('ID', 'SN', '南苏拉威西', 'South Sulawesi')
  ],
  AU: [
    region('AU', 'NSW', '新南威尔士', 'New South Wales'),
    region('AU', 'VIC', '维多利亚', 'Victoria'),
    region('AU', 'QLD', '昆士兰', 'Queensland'),
    region('AU', 'WA', '西澳大利亚', 'Western Australia'),
    region('AU', 'SA', '南澳大利亚', 'South Australia'),
    region('AU', 'TAS', '塔斯马尼亚', 'Tasmania'),
    region('AU', 'ACT', '首都领地', 'Australian Capital Territory'),
    region('AU', 'NT', '北领地', 'Northern Territory')
  ],
  GB: [
    region('GB', 'ENG', '英格兰', 'England'),
    region('GB', 'SCT', '苏格兰', 'Scotland'),
    region('GB', 'WLS', '威尔士', 'Wales'),
    region('GB', 'NIR', '北爱尔兰', 'Northern Ireland'),
    region('GB', 'LND', '伦敦', 'London'),
    region('GB', 'MAN', '曼彻斯特', 'Manchester'),
    region('GB', 'BIR', '伯明翰', 'Birmingham')
  ],
  DE: [
    region('DE', 'BW', '巴登-符腾堡', 'Baden-Württemberg'),
    region('DE', 'BY', '巴伐利亚', 'Bavaria'),
    region('DE', 'BE', '柏林', 'Berlin'),
    region('DE', 'BB', '勃兰登堡', 'Brandenburg'),
    region('DE', 'HB', '不来梅', 'Bremen'),
    region('DE', 'HH', '汉堡', 'Hamburg'),
    region('DE', 'HE', '黑森', 'Hesse'),
    region('DE', 'MV', '梅克伦堡', 'Mecklenburg-Vorpommern'),
    region('DE', 'NI', '下萨克森', 'Lower Saxony'),
    region('DE', 'NW', '北莱茵-威斯特法伦', 'North Rhine-Westphalia'),
    region('DE', 'RP', '莱茵兰', 'Rhineland-Palatinate'),
    region('DE', 'SL', '萨尔', 'Saarland'),
    region('DE', 'SN', '萨克森', 'Saxony'),
    region('DE', 'ST', '萨克森-安哈尔特', 'Saxony-Anhalt'),
    region('DE', 'SH', '石勒苏益格', 'Schleswig-Holstein'),
    region('DE', 'TH', '图林根', 'Thuringia')
  ],
  FR: [
    region('FR', 'ARA', '奥弗涅-罗讷-阿尔卑斯', 'Auvergne-Rhône-Alpes'),
    region('FR', 'BFC', '勃艮第', 'Bourgogne-Franche-Comté'),
    region('FR', 'BRE', '布列塔尼', 'Brittany'),
    region('FR', 'CVL', '中央-卢瓦尔', 'Centre-Val de Loire'),
    region('FR', 'COR', '科西嘉', 'Corsica'),
    region('FR', 'GES', '大东部', 'Grand Est'),
    region('FR', 'HDF', '上法兰西', 'Hauts-de-France'),
    region('FR', 'IDF', '法兰西岛', 'Île-de-France'),
    region('FR', 'NOR', '诺曼底', 'Normandy'),
    region('FR', 'NAQ', '新阿基坦', 'Nouvelle-Aquitaine'),
    region('FR', 'OCC', '奥克西塔尼', 'Occitanie'),
    region('FR', 'PDL', '卢瓦尔', 'Pays de la Loire'),
    region('FR', 'PAC', '普罗旺斯', "Provence-Alpes-Côte d'Azur")
  ],
  IT: [
    region('IT', '65', '阿布鲁佐', 'Abruzzo'),
    region('IT', '77', '巴斯ilicata', 'Basilicata'),
    region('IT', '78', '卡拉布里亚', 'Calabria'),
    region('IT', '72', '坎帕尼亚', 'Campania'),
    region('IT', '45', '艾米利亚', 'Emilia-Romagna'),
    region('IT', '36', '弗留利', 'Friuli-Venezia Giulia'),
    region('IT', '62', '拉齐奥', 'Lazio'),
    region('IT', '42', '利古里亚', 'Liguria'),
    region('IT', '25', '伦巴第', 'Lombardy'),
    region('IT', '57', '马尔凯', 'Marche'),
    region('IT', '67', '莫利塞', 'Molise'),
    region('IT', '21', '皮埃蒙特', 'Piedmont'),
    region('IT', '75', '普利亚', 'Apulia'),
    region('IT', '88', '撒丁', 'Sardinia'),
    region('IT', '82', '西西里', 'Sicily'),
    region('IT', '52', '托斯卡纳', 'Tuscany'),
    region('IT', '32', '特伦蒂诺', 'Trentino-Alto Adige'),
    region('IT', '55', '翁布里亚', 'Umbria'),
    region('IT', '34', '威内托', 'Veneto'),
    region('IT', '23', '瓦莱达奥斯塔', "Valle d'Aosta")
  ],
  ES: [
    region('ES', 'AN', '安达卢西亚', 'Andalusia'),
    region('ES', 'AR', '阿拉贡', 'Aragon'),
    region('ES', 'AS', '阿斯图里亚斯', 'Asturias'),
    region('ES', 'IB', '巴利阿里', 'Balearic Islands'),
    region('ES', 'PV', '巴斯克', 'Basque Country'),
    region('ES', 'CN', '加那利', 'Canary Islands'),
    region('ES', 'CB', '坎塔布里亚', 'Cantabria'),
    region('ES', 'CL', '卡斯蒂利亚', 'Castile and León'),
    region('ES', 'CM', '卡斯蒂利亚', 'Castile-La Mancha'),
    region('ES', 'CT', '加泰罗尼亚', 'Catalonia'),
    region('ES', 'EX', '埃斯特雷马杜拉', 'Extremadura'),
    region('ES', 'GA', '加利西亚', 'Galicia'),
    region('ES', 'MD', '马德里', 'Madrid'),
    region('ES', 'MC', '穆尔西亚', 'Murcia'),
    region('ES', 'NC', '纳瓦拉', 'Navarre'),
    region('ES', 'RI', '拉里奥哈', 'La Rioja'),
    region('ES', 'VC', '瓦伦西亚', 'Valencia')
  ],
  NL: [
    region('NL', 'NH', '北荷兰', 'North Holland'),
    region('NL', 'ZH', '南荷兰', 'South Holland'),
    region('NL', 'UT', '乌得勒支', 'Utrecht'),
    region('NL', 'NB', '北布拉班特', 'North Brabant'),
    region('NL', 'GE', '海尔德兰', 'Gelderland')
  ],
  CA: [
    region('CA', 'AB', '阿尔伯塔', 'Alberta'),
    region('CA', 'BC', '不列颠哥伦比亚', 'British Columbia'),
    region('CA', 'MB', '曼尼托巴', 'Manitoba'),
    region('CA', 'NB', '新不伦瑞克', 'New Brunswick'),
    region('CA', 'NL', '纽芬兰', 'Newfoundland and Labrador'),
    region('CA', 'NS', '新斯科舍', 'Nova Scotia'),
    region('CA', 'NT', '西北领地', 'Northwest Territories'),
    region('CA', 'NU', '努纳武特', 'Nunavut'),
    region('CA', 'ON', '安大略', 'Ontario'),
    region('CA', 'PE', '爱德华王子岛', 'Prince Edward Island'),
    region('CA', 'QC', '魁北克', 'Quebec'),
    region('CA', 'SK', '萨斯喀彻温', 'Saskatchewan'),
    region('CA', 'YT', '育空', 'Yukon')
  ],
  BR: [
    region('BR', 'AC', '阿克里', 'Acre'),
    region('BR', 'AL', '阿拉戈斯', 'Alagoas'),
    region('BR', 'AP', '阿马帕', 'Amapá'),
    region('BR', 'AM', '亚马孙', 'Amazonas'),
    region('BR', 'BA', '巴伊亚', 'Bahia'),
    region('BR', 'CE', '塞阿拉', 'Ceará'),
    region('BR', 'DF', '联邦区', 'Distrito Federal'),
    region('BR', 'ES', '圣埃斯皮里图', 'Espírito Santo'),
    region('BR', 'GO', '戈亚斯', 'Goiás'),
    region('BR', 'MA', '马拉尼昂', 'Maranhão'),
    region('BR', 'MT', '马托格罗索', 'Mato Grosso'),
    region('BR', 'MS', '南马托格罗索', 'Mato Grosso do Sul'),
    region('BR', 'MG', '米纳斯吉拉斯', 'Minas Gerais'),
    region('BR', 'PA', '帕拉', 'Pará'),
    region('BR', 'PB', '帕拉伊巴', 'Paraíba'),
    region('BR', 'PR', '巴拉那', 'Paraná'),
    region('BR', 'PE', '伯南布哥', 'Pernambuco'),
    region('BR', 'PI', '皮奥伊', 'Piauí'),
    region('BR', 'RJ', '里约热内卢', 'Rio de Janeiro'),
    region('BR', 'RN', '北里奥格兰德', 'Rio Grande do Norte'),
    region('BR', 'RS', '南里奥格兰德', 'Rio Grande do Sul'),
    region('BR', 'RO', '朗多尼亚', 'Rondônia'),
    region('BR', 'RR', '罗赖马', 'Roraima'),
    region('BR', 'SC', '圣卡塔琳娜', 'Santa Catarina'),
    region('BR', 'SP', '圣保罗', 'São Paulo'),
    region('BR', 'SE', '塞尔希培', 'Sergipe'),
    region('BR', 'TO', '托坎廷斯', 'Tocantins')
  ],
  MX: [
    region('MX', 'AGU', '阿瓜斯卡连特斯', 'Aguascalientes'),
    region('MX', 'BCN', '下加利福尼亚', 'Baja California'),
    region('MX', 'BCS', '南下加利福尼亚', 'Baja California Sur'),
    region('MX', 'CAM', '坎佩切', 'Campeche'),
    region('MX', 'CHP', '恰帕斯', 'Chiapas'),
    region('MX', 'CHH', '奇瓦瓦', 'Chihuahua'),
    region('MX', 'CMX', '墨西哥城', 'Mexico City'),
    region('MX', 'COA', '科阿韦拉', 'Coahuila'),
    region('MX', 'COL', '科利马', 'Colima'),
    region('MX', 'DUR', '杜兰戈', 'Durango'),
    region('MX', 'GUA', '瓜纳华托', 'Guanajuato'),
    region('MX', 'GRO', '格雷罗', 'Guerrero'),
    region('MX', 'HID', '伊达尔戈', 'Hidalgo'),
    region('MX', 'JAL', '哈利斯科', 'Jalisco'),
    region('MX', 'MEX', '墨西哥州', 'México'),
    region('MX', 'MIC', '米却肯', 'Michoacán'),
    region('MX', 'MOR', '莫雷洛斯', 'Morelos'),
    region('MX', 'NAY', '纳亚里特', 'Nayarit'),
    region('MX', 'NLE', '新莱昂', 'Nuevo León'),
    region('MX', 'OAX', '瓦哈卡', 'Oaxaca'),
    region('MX', 'PUE', '普埃布拉', 'Puebla'),
    region('MX', 'QUE', '克雷塔罗', 'Querétaro'),
    region('MX', 'ROO', '金塔纳罗奥', 'Quintana Roo'),
    region('MX', 'SLP', '圣路易斯波托西', 'San Luis Potosí'),
    region('MX', 'SIN', '锡那罗亚', 'Sinaloa'),
    region('MX', 'SON', '索诺拉', 'Sonora'),
    region('MX', 'TAB', '塔巴斯科', 'Tabasco'),
    region('MX', 'TAM', '塔毛利帕斯', 'Tamaulipas'),
    region('MX', 'TLA', '特拉斯卡拉', 'Tlaxcala'),
    region('MX', 'VER', '韦拉克鲁斯', 'Veracruz'),
    region('MX', 'YUC', '尤卡坦', 'Yucatán'),
    region('MX', 'ZAC', '萨卡特卡斯', 'Zacatecas')
  ],
  AE: [
    region('AE', 'DU', '迪拜', 'Dubai'),
    region('AE', 'AZ', '阿布扎比', 'Abu Dhabi'),
    region('AE', 'SH', '沙迦', 'Sharjah'),
    region('AE', 'AJ', '阿治曼', 'Ajman')
  ],
  SA: [
    region('SA', '01', '利雅得', 'Riyadh'),
    region('SA', '02', '麦加', 'Makkah'),
    region('SA', '03', '东部', 'Eastern Province'),
    region('SA', '04', '麦地那', 'Madinah')
  ],
  TR: [
    region('TR', '34', '伊斯坦布尔', 'Istanbul'),
    region('TR', '06', '安卡拉', 'Ankara'),
    region('TR', '35', '伊兹密尔', 'Izmir'),
    region('TR', '07', '安塔利亚', 'Antalya'),
    region('TR', '16', '布尔萨', 'Bursa'),
    region('TR', '01', '阿达纳', 'Adana'),
    region('TR', '42', '科尼亚', 'Konya'),
    region('TR', '33', '梅尔辛', 'Mersin'),
    region('TR', '41', '科贾埃利', 'Kocaeli')
  ],
  PL: [
    region('PL', 'MZ', '马佐夫舍', 'Masovian'),
    region('PL', 'MA', '小波兰', 'Lesser Poland'),
    region('PL', 'DS', '下西里西亚', 'Lower Silesian'),
    region('PL', 'WP', '大波兰', 'Greater Poland'),
    region('PL', 'SL', '西里西亚', 'Silesian'),
    region('PL', 'PM', '滨海', 'Pomeranian'),
    region('PL', 'LD', '罗兹', 'Łódź')
  ],
  SE: [
    region('SE', 'AB', '斯德哥尔摩', 'Stockholm'),
    region('SE', 'O', '西约塔兰', 'Västra Götaland'),
    region('SE', 'M', '斯科讷', 'Skåne'),
    region('SE', 'E', '东约塔兰', 'Östergötland'),
    region('SE', 'C', '乌普萨拉', 'Uppsala')
  ],
  CH: [
    region('CH', 'ZH', '苏黎世', 'Zürich'),
    region('CH', 'BE', '伯尔尼', 'Bern'),
    region('CH', 'GE', '日内瓦', 'Geneva'),
    region('CH', 'VD', '沃州', 'Vaud'),
    region('CH', 'BS', '巴塞尔', 'Basel-Stadt'),
    region('CH', 'TI', '提契诺', 'Ticino')
  ],
  AT: [
    region('AT', '9', '维也纳', 'Vienna'),
    region('AT', '6', '施蒂利亚', 'Styria'),
    region('AT', '4', '上奥地利', 'Upper Austria'),
    region('AT', '7', '蒂罗尔', 'Tyrol'),
    region('AT', '5', '萨尔茨堡', 'Salzburg'),
    region('AT', '8', '福拉尔贝格', 'Vorarlberg')
  ],
  BE: [
    region('BE', 'BRU', '布鲁塞尔', 'Brussels'),
    region('BE', 'VLG', '弗拉芒', 'Flanders'),
    region('BE', 'WAL', '瓦隆', 'Wallonia')
  ],
  PT: [
    region('PT', '11', '里斯本', 'Lisbon'),
    region('PT', '13', '波尔图', 'Porto'),
    region('PT', '15', '塞图巴尔', 'Setúbal'),
    region('PT', '08', '法鲁', 'Faro')
  ],
  IE: [
    region('IE', 'D', '都柏林', 'Dublin'),
    region('IE', 'C', '科克', 'Cork'),
    region('IE', 'G', '戈尔韦', 'Galway')
  ],
  IL: [
    region('IL', 'TA', '特拉维夫', 'Tel Aviv'),
    region('IL', 'JM', '耶路撒冷', 'Jerusalem'),
    region('IL', 'HA', '海法', 'Haifa'),
    region('IL', 'M', '中央', 'Central District')
  ],
  ZA: [
    region('ZA', 'GP', '豪登', 'Gauteng'),
    region('ZA', 'WC', '西开普', 'Western Cape'),
    region('ZA', 'KZN', '夸祖鲁-纳塔尔', 'KwaZulu-Natal'),
    region('ZA', 'EC', '东开普', 'Eastern Cape'),
    region('ZA', 'MP', '普马兰加', 'Mpumalanga')
  ],
  EG: [
    region('EG', 'C', '开罗', 'Cairo'),
    region('EG', 'ALX', '亚历山大', 'Alexandria'),
    region('EG', 'GZ', '吉萨', 'Giza'),
    region('EG', 'SHR', '东部', 'Sharqia')
  ],
  PK: [
    region('PK', 'SD', '信德', 'Sindh'),
    region('PK', 'PB', '旁遮普', 'Punjab'),
    region('PK', 'IS', '伊斯兰堡', 'Islamabad'),
    region('PK', 'KP', '开伯尔', 'Khyber Pakhtunkhwa'),
    region('PK', 'BA', '俾路支', 'Balochistan')
  ],
  BD: [
    region('BD', 'C', '达卡', 'Dhaka'),
    region('BD', 'B', '吉大港', 'Chittagong'),
    region('BD', 'A', '巴里萨尔', 'Barisal'),
    region('BD', 'D', '库尔纳', 'Khulna')
  ],
  AR: [
    region('AR', 'C', '布宜诺斯艾利斯', 'Buenos Aires'),
    region('AR', 'X', '科尔多瓦', 'Córdoba'),
    region('AR', 'S', '圣菲', 'Santa Fe'),
    region('AR', 'M', '门多萨', 'Mendoza')
  ],
  CL: [
    region('CL', 'RM', '圣地亚哥', 'Santiago'),
    region('CL', 'VS', '瓦尔帕莱索', 'Valparaíso'),
    region('CL', 'BI', '比奥比奥', 'Biobío'),
    region('CL', 'ML', '马乌莱', 'Maule')
  ],
  CO: [
    region('CO', 'DC', '波哥大', 'Bogotá'),
    region('CO', 'ANT', '安蒂奥基亚', 'Antioquia'),
    region('CO', 'VAC', '瓦耶', 'Valle del Cauca'),
    region('CO', 'ATL', '大西洋', 'Atlántico')
  ],
  PE: [
    region('PE', 'LIM', '利马', 'Lima'),
    region('PE', 'ARE', '阿雷基帕', 'Arequipa'),
    region('PE', 'LAL', '拉利伯塔德', 'La Libertad'),
    region('PE', 'CUS', '库斯科', 'Cusco')
  ],
  NO: [
    region('NO', '03', '奥斯陆', 'Oslo'),
    region('NO', '46', '韦斯特兰', 'Vestland'),
    region('NO', '11', '罗加兰', 'Rogaland'),
    region('NO', '50', '特伦德拉格', 'Trøndelag')
  ],
  DK: [
    region('DK', '84', '首都', 'Capital Region'),
    region('DK', '82', '中日德兰', 'Central Denmark'),
    region('DK', '83', '南丹麦', 'Southern Denmark'),
    region('DK', '85', '西兰', 'Zealand')
  ],
  FI: [
    region('FI', '18', '新地区', 'Uusimaa'),
    region('FI', '09', '凯努', 'Kainuu'),
    region('FI', '11', '皮尔卡', 'Pirkanmaa'),
    region('FI', '19', '西南芬兰', 'Southwest Finland')
  ],
  UA: [
    region('UA', '30', '基辅', 'Kyiv'),
    region('UA', '63', '哈尔科夫', 'Kharkiv'),
    region('UA', '51', '敖德萨', 'Odesa'),
    region('UA', '46', '利沃夫', 'Lviv'),
    region('UA', '05', '文尼察', 'Vinnytsia'),
    region('UA', '12', '第聂伯罗', 'Dnipropetrovsk')
  ],
  RU: [
    region('RU', 'MOW', '莫斯科', 'Moscow'),
    region('RU', 'SPE', '圣彼得堡', 'Saint Petersburg'),
    region('RU', 'SVE', '斯维尔德洛夫斯克', 'Sverdlovsk Oblast'),
    region('RU', 'NVS', '新西伯利亚', 'Novosibirsk Oblast'),
    region('RU', 'TA', '鞑靼斯坦', 'Tatarstan'),
    region('RU', 'KDA', '克拉斯诺达尔', 'Krasnodar Krai'),
    region('RU', 'ROS', '罗斯托夫', 'Rostov Oblast'),
    region('RU', 'BA', '巴什基尔', 'Bashkortostan'),
    region('RU', 'CHE', '车里雅宾斯克', 'Chelyabinsk Oblast'),
    region('RU', 'SAM', '萨马拉', 'Samara Oblast')
  ],
  NG: [
    region('NG', 'LA', '拉各斯', 'Lagos'),
    region('NG', 'FC', '联邦首都', 'Abuja Federal Capital Territory'),
    region('NG', 'RI', '河流', 'Rivers'),
    region('NG', 'KN', '卡诺', 'Kano')
  ],
  KE: [
    region('KE', '30', '内罗毕', 'Nairobi'),
    region('KE', '01', '巴林戈', 'Baringo'),
    region('KE', '47', '尼扬扎', 'Nyanza')
  ],
  KZ: [
    region('KZ', 'ALA', '阿拉木图', 'Almaty'),
    region('KZ', 'AST', '阿斯塔纳', 'Astana'),
    region('KZ', 'SHY', '奇姆肯特', 'Shymkent')
  ],
  QA: [
    region('QA', 'DA', '多哈', 'Doha'),
    region('QA', 'RA', '赖扬', 'Al Rayyan')
  ],
  KW: [
    region('KW', 'KU', '科威特', 'Al Asimah'),
    region('KW', 'AH', '艾哈迈迪', 'Al Ahmadi')
  ],
  LK: [
    region('LK', '1', '西部', 'Western'),
    region('LK', '3', '南部', 'Southern'),
    region('LK', '4', '北部', 'Northern')
  ],
  NP: [
    region('NP', 'P3', '巴格马蒂', 'Bagmati'),
    region('NP', 'P4', '甘达基', 'Gandaki')
  ],
  MM: [
    region('MM', '06', '仰光', 'Yangon'),
    region('MM', '04', '曼德勒', 'Mandalay'),
    region('MM', '17', '内比都', 'Naypyidaw')
  ],
  GR: [
    region('GR', 'I', '阿提卡', 'Attica'),
    region('GR', 'B', '中马其顿', 'Central Macedonia'),
    region('GR', 'M', '克里特', 'Crete')
  ],
  CZ: [
    region('CZ', '10', '布拉格', 'Prague'),
    region('CZ', '64', '南摩拉维亚', 'South Moravian'),
    region('CZ', '42', '乌斯季', 'Ústí nad Labem')
  ],
  HU: [
    region('HU', 'BU', '布达佩斯', 'Budapest'),
    region('HU', 'PE', '佩斯', 'Pest'),
    region('HU', 'GS', '久尔', 'Győr-Moson-Sopron')
  ],
  RO: [
    region('RO', 'B', '布加勒斯特', 'Bucharest'),
    region('RO', 'CJ', '克卢日', 'Cluj'),
    region('RO', 'TM', '蒂米什', 'Timiș')
  ],
  NZ: [
    region('NZ', 'AUK', '奥克兰', 'Auckland'),
    region('NZ', 'WGN', '惠灵顿', 'Wellington'),
    region('NZ', 'CAN', '坎特伯雷', 'Canterbury'),
    region('NZ', 'OTA', '奥塔哥', 'Otago'),
    region('NZ', 'WKO', '怀卡托', 'Waikato'),
    region('NZ', 'BOP', '丰盛湾', 'Bay of Plenty'),
    region('NZ', 'MWT', '马纳瓦图', 'Manawatū-Whanganui')
  ]
}

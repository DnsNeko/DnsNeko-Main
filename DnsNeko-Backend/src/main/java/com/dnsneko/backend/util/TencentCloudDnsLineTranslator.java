package com.dnsneko.backend.util;

import java.util.Map;

public final class TencentCloudDnsLineTranslator {

    private static final Map<String, String> ZH_CN = Map.ofEntries(
            Map.entry("Default", "默认"), Map.entry("Worldwide", "全球"), Map.entry("North America", "北美洲"), Map.entry("Antigua and Barbuda", "安提瓜和巴布达"), Map.entry("Anguilla", "安圭拉"),
            Map.entry("Netherlands Antilles", "荷属安的列斯"), Map.entry("Barbados", "巴巴多斯"), Map.entry("Saint Barthelemy", "圣巴泰勒米"), Map.entry("Bermuda", "百慕大"), Map.entry("Caribbean Netherlands", "荷兰加勒比区"),
            Map.entry("Bahamas", "巴哈马"), Map.entry("Belize", "伯利兹"), Map.entry("Canada", "加拿大"), Map.entry("Costa Rica", "哥斯达黎加"), Map.entry("Cuba", "古巴"),
            Map.entry("Curacao", "库拉索"), Map.entry("The Dominican Republic", "多米尼加共和国"), Map.entry("The Commonwealth of Dominica", "多米尼克国"), Map.entry("Grenada", "格林纳达"), Map.entry("Greenland", "格陵兰"),
            Map.entry("Guadeloupe", "瓜德罗普"), Map.entry("Guatemala", "危地马拉"), Map.entry("Honduras", "洪都拉斯"), Map.entry("Haiti", "海地"), Map.entry("Jamaica", "牙买加"),
            Map.entry("Saint Kitts and Nevis", "圣基茨和尼维斯"), Map.entry("Cayman Islands", "开曼群岛"), Map.entry("Saint Lucia", "圣卢西亚"), Map.entry("Saint Martin", "圣马丁"), Map.entry("Martinique", "马提尼克"),
            Map.entry("Montserrat", "蒙特塞拉特"), Map.entry("Mexico", "墨西哥"), Map.entry("Nicaragua", "尼加拉瓜"), Map.entry("Panama", "巴拿马"), Map.entry("Saint Piel and Miquelon Islands", "圣皮埃尔和密克隆群岛"),
            Map.entry("Puerto Rico", "波多黎各"), Map.entry("El Salvador", "萨尔瓦多"), Map.entry("Sint Maarten", "荷属圣马丁"), Map.entry("Turks and Caicos Islands", "特克斯和凯科斯群岛"), Map.entry("Trinidad and Tobago", "特立尼达和多巴哥"),
            Map.entry("U.S. Minor Outlying Islands", "美国本土外小岛屿"), Map.entry("United States", "美国"), Map.entry("Saint Vincent and the Grenadines", "圣文森特和格林纳丁斯"), Map.entry("British Virgin Islands", "英属维尔京群岛"), Map.entry("United States Virgin Islands", "美属维尔京群岛"),
            Map.entry("Oceania", "大洋洲"), Map.entry("Eastern Samoa", "东萨摩亚"), Map.entry("Australia", "澳大利亚"), Map.entry("Cocos Islands", "科科斯群岛"), Map.entry("Cook Islands", "库克群岛"),
            Map.entry("Christmas Island", "圣诞岛"), Map.entry("Fiji", "斐济"), Map.entry("Micronesia", "密克罗尼西亚"), Map.entry("Guam", "关岛"), Map.entry("Kiribati", "基里巴斯"),
            Map.entry("Marshall Islands", "马绍尔群岛"), Map.entry("Northern Mariana Islands", "北马里亚纳群岛"), Map.entry("New Caledonia", "新喀里多尼亚"), Map.entry("Norfolk Island", "诺福克岛"), Map.entry("Nauru", "瑙鲁"),
            Map.entry("Niue", "纽埃"), Map.entry("New Zealand", "新西兰"), Map.entry("Polynesia", "波利尼西亚"), Map.entry("Papua New Guinea", "巴布亚新几内亚"), Map.entry("Pitcairn Island", "皮特凯恩岛"),
            Map.entry("Palau", "帕劳"), Map.entry("Solomon Islands", "所罗门群岛"), Map.entry("Tokelau Islands", "托克劳群岛"), Map.entry("Tonga", "汤加"), Map.entry("Tuvalu", "图瓦卢"),
            Map.entry("Vanuatu", "瓦努阿图"), Map.entry("Wallis and Futuna Islands", "瓦利斯和富图纳群岛"), Map.entry("Western Samoa", "西萨摩亚"), Map.entry("Africa", "非洲"), Map.entry("Angola", "安哥拉"),
            Map.entry("Burkina Faso", "布基纳法索"), Map.entry("Burundi", "布隆迪"), Map.entry("Benin", "贝宁"), Map.entry("Botswana", "博茨瓦纳"), Map.entry("The Democratic Republic of the Congo", "刚果民主共和国"),
            Map.entry("Central Africa", "中非"), Map.entry("The Republic of Congo", "刚果共和国"), Map.entry("Ivory Coast", "科特迪瓦"), Map.entry("Cameroon", "喀麦隆"), Map.entry("Cape Verde", "佛得角"),
            Map.entry("Djibouti", "吉布提"), Map.entry("Algeria", "阿尔及利亚"), Map.entry("Egypt", "埃及"), Map.entry("Western Sahara", "西撒哈拉"), Map.entry("Eritrea", "厄立特里亚"),
            Map.entry("Ethiopia", "埃塞俄比亚"), Map.entry("Gabon", "加蓬"), Map.entry("Ghana", "加纳"), Map.entry("Gambia", "冈比亚"), Map.entry("Guinea", "几内亚"),
            Map.entry("Equatorial Guinea", "赤道几内亚"), Map.entry("Guinea-Bissau", "几内亚比绍"), Map.entry("British Indian Ocean Territory", "英属印度洋领地"), Map.entry("Kenya", "肯尼亚"), Map.entry("Comoros", "科摩罗"),
            Map.entry("Liberia", "利比里亚"), Map.entry("Lesotho", "莱索托"), Map.entry("Libya", "利比亚"), Map.entry("Morocco", "摩洛哥"), Map.entry("Madagascar", "马达加斯加"),
            Map.entry("Mali", "马里"), Map.entry("Mauritania", "毛里塔尼亚"), Map.entry("Mauritius", "毛里求斯"), Map.entry("Malawi", "马拉维"), Map.entry("Mozambique", "莫桑比克"),
            Map.entry("Namibia", "纳米比亚"), Map.entry("Niger", "尼日尔"), Map.entry("Nigeria", "尼日利亚"), Map.entry("French Reunion Island", "法属留尼汪岛"), Map.entry("Rwanda", "卢旺达"),
            Map.entry("Seychelles", "塞舌尔"), Map.entry("Sudan", "苏丹"), Map.entry("Saint Helena", "圣赫勒拿"), Map.entry("Sierra Leone", "塞拉利昂"), Map.entry("Senegal", "塞内加尔"),
            Map.entry("Somalia", "索马里"), Map.entry("South Sudan", "南苏丹"), Map.entry("Sao Tome and Principe", "圣多美和普林西比"), Map.entry("Swaziland", "斯威士兰"), Map.entry("Chad", "乍得"),
            Map.entry("Togo", "多哥"), Map.entry("Tunisia", "突尼斯"), Map.entry("Tanzania", "坦桑尼亚"), Map.entry("Uganda", "乌干达"), Map.entry("Mayotte", "马约特"),
            Map.entry("South Africa", "南非"), Map.entry("Zambia", "赞比亚"), Map.entry("Zimbabwe", "津巴布韦"), Map.entry("Antarctica", "南极洲"), Map.entry("Bouvet Island", "布韦岛"),
            Map.entry("Heard and Mcdonald Islands", "赫德岛和麦克唐纳群岛"), Map.entry("French Southern Territories", "法属南部领地"), Map.entry("South America", "南美洲"), Map.entry("Argentina", "阿根廷"), Map.entry("Aruba", "阿鲁巴"),
            Map.entry("Bolivia", "玻利维亚"), Map.entry("Brazil", "巴西"), Map.entry("Chile", "智利"), Map.entry("Columbia", "哥伦比亚"), Map.entry("Ecuador", "厄瓜多尔"),
            Map.entry("Falkland Islands", "福克兰群岛"), Map.entry("French Guiana", "法属圭亚那"), Map.entry("South Georgia and The South Sandwich Islands", "南乔治亚和南桑威奇群岛"), Map.entry("Guyana", "圭亚那"), Map.entry("Peru", "秘鲁"),
            Map.entry("Paraguay", "巴拉圭"), Map.entry("Suriname", "苏里南"), Map.entry("Uruguay", "乌拉圭"), Map.entry("Venezuela", "委内瑞拉"), Map.entry("Europe", "欧洲"),
            Map.entry("Andorra", "安道尔"), Map.entry("Albania", "阿尔巴尼亚"), Map.entry("Austria", "奥地利"), Map.entry("Aland Islands", "奥兰群岛"), Map.entry("Bosnia and Herzegovina", "波斯尼亚和黑塞哥维那"),
            Map.entry("Belgium", "比利时"), Map.entry("Bulgaria", "保加利亚"), Map.entry("Belarus", "白俄罗斯"), Map.entry("Switzerland", "瑞士"), Map.entry("Slovak Republic", "斯洛伐克共和国"),
            Map.entry("Czech Republic", "捷克共和国"), Map.entry("Germany", "德国"), Map.entry("Denmark", "丹麦"), Map.entry("Estonia", "爱沙尼亚"), Map.entry("Spain", "西班牙"),
            Map.entry("Finland", "芬兰"), Map.entry("Faroe Islands", "法罗群岛"), Map.entry("France", "法国"), Map.entry("United Kingdom", "英国"), Map.entry("Guernsey", "根西岛"),
            Map.entry("Gibraltar", "直布罗陀"), Map.entry("Greece", "希腊"), Map.entry("Croatia", "克罗地亚"), Map.entry("Hungary", "匈牙利"), Map.entry("Ireland", "爱尔兰"),
            Map.entry("Isle of Man", "马恩岛"), Map.entry("Iceland", "冰岛"), Map.entry("Italy", "意大利"), Map.entry("Jersey", "泽西岛"), Map.entry("Liechtenstein", "列支敦士登"),
            Map.entry("Lithuania", "立陶宛"), Map.entry("Luxembourg", "卢森堡"), Map.entry("Latvia", "拉脱维亚"), Map.entry("Monaco", "摩纳哥"), Map.entry("Moldova", "摩尔多瓦"),
            Map.entry("Montenegro", "黑山"), Map.entry("Macedonia", "马其顿"), Map.entry("Malta", "马耳他"), Map.entry("Netherlands", "荷兰"), Map.entry("Norway", "挪威"),
            Map.entry("Poland", "波兰"), Map.entry("Portugal", "葡萄牙"), Map.entry("Rumania", "罗马尼亚"), Map.entry("Serbia", "塞尔维亚"), Map.entry("Russia", "俄罗斯"),
            Map.entry("Sweden", "瑞典"), Map.entry("Slovenia", "斯洛文尼亚"), Map.entry("Svalbard and Jan Mayen Islands", "斯瓦尔巴和扬马延群岛"), Map.entry("Slovakia", "斯洛伐克"), Map.entry("San Marino", "圣马力诺"),
            Map.entry("Ukraine", "乌克兰"), Map.entry("Vatican", "梵蒂冈"), Map.entry("Crimea", "克里米亚"), Map.entry("Luhansk", "卢甘斯克"), Map.entry("donetsk", "顿涅茨克"),
            Map.entry("Asia", "亚洲"), Map.entry("United Arab Emirates", "阿拉伯联合酋长国"), Map.entry("Afghanistan", "阿富汗"), Map.entry("Armenia", "亚美尼亚"), Map.entry("Azerbaijan", "阿塞拜疆"),
            Map.entry("Bangladesh", "孟加拉国"), Map.entry("Bahrain", "巴林"), Map.entry("Brunei Darussalam", "文莱达鲁萨兰国"), Map.entry("Bhutan", "不丹"), Map.entry("China", "中国"),
            Map.entry("Cyprus", "塞浦路斯"), Map.entry("Georgia", "格鲁吉亚"), Map.entry("Indonesia", "印度尼西亚"), Map.entry("Israel", "以色列"), Map.entry("India", "印度"),
            Map.entry("Iraq", "伊拉克"), Map.entry("Iran", "伊朗"), Map.entry("Jordan", "约旦"), Map.entry("Japan", "日本"), Map.entry("Kyrgyzstan", "吉尔吉斯斯坦"),
            Map.entry("Cambodia", "柬埔寨"), Map.entry("North Korea", "朝鲜"), Map.entry("South Korea", "韩国"), Map.entry("Kuwait", "科威特"), Map.entry("Kazakhstan", "哈萨克斯坦"),
            Map.entry("Laos", "老挝"), Map.entry("Lebanon", "黎巴嫩"), Map.entry("Sri Lanka", "斯里兰卡"), Map.entry("Myanmar", "缅甸"), Map.entry("Mongolia", "蒙古"),
            Map.entry("Maldives", "马尔代夫"), Map.entry("Malaysia", "马来西亚"), Map.entry("Nepal", "尼泊尔"), Map.entry("Oman", "阿曼"), Map.entry("Philippines", "菲律宾"),
            Map.entry("Pakistan", "巴基斯坦"), Map.entry("Palestine", "巴勒斯坦"), Map.entry("Qatar", "卡塔尔"), Map.entry("Saudi Arabia", "沙特阿拉伯"), Map.entry("Singapore", "新加坡"),
            Map.entry("Syria", "叙利亚"), Map.entry("Thailand", "泰国"), Map.entry("Tajikistan", "塔吉克斯坦"), Map.entry("East Timor", "东帝汶"), Map.entry("Turkmenistan", "土库曼斯坦"),
            Map.entry("Turkey", "土耳其"), Map.entry("Uzbekistan", "乌兹别克斯坦"), Map.entry("Vietnam", "越南"), Map.entry("Yemen", "也门"), Map.entry("Search engine", "搜索引擎"),
            Map.entry("Baidu", "百度"), Map.entry("Google", "谷歌"), Map.entry("Youdao", "有道"), Map.entry("Bing", "必应"), Map.entry("Sogou", "搜狗"),
            Map.entry("Qihoo", "奇虎"), Map.entry("Custom Line Group", "自定义线路分组"), Map.entry("Custom Line", "自定义线路")
    );

    private TencentCloudDnsLineTranslator() {
    }

    public static String toZhCn(String line) {
        if (line == null || line.isBlank()) {
            return line;
        }
        return ZH_CN.getOrDefault(line, line);
    }
}

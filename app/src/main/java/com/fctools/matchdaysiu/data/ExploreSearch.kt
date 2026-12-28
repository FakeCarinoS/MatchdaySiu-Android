package com.fctools.matchdaysiu.data

// Pure Kotlin port of harmony-app/entry/src/main/ets/model/ExploreSearch.ets.
// Only the alias table and the search/score helpers live here: no ArkUI, no i18n `t`.

private data class McAliasEntry(val key: String, val target: String)

private val SEARCH_ALIASES: List<McAliasEntry> = listOf(
    McAliasEntry("C罗", "Cristiano Ronaldo"),
    McAliasEntry("总裁", "Cristiano Ronaldo"),
    McAliasEntry("CR7", "Cristiano Ronaldo"),
    McAliasEntry("梅西", "Lionel Messi"),
    McAliasEntry("梅老板", "Lionel Messi"),
    McAliasEntry("球王", "Lionel Messi"),
    McAliasEntry("LM10", "Lionel Messi"),
    McAliasEntry("内马尔", "Neymar"),
    McAliasEntry("内少", "Neymar"),
    McAliasEntry("姆巴佩", "Kylian Mbappe"),
    McAliasEntry("姆总", "Kylian Mbappe"),
    McAliasEntry("姆总监", "Kylian Mbappe"),
    McAliasEntry("神龟", "Kylian Mbappe"),
    McAliasEntry("哈兰德", "Erling Haaland"),
    McAliasEntry("魔人", "Erling Haaland"),
    McAliasEntry("魔人布欧", "Erling Haaland"),
    McAliasEntry("莱万", "Robert Lewandowski"),
    McAliasEntry("凯恩", "Harry Kane"),
    McAliasEntry("孙兴慜", "Son Heung-min"),
    McAliasEntry("孙哥", "Son Heung-min"),
    McAliasEntry("萨拉赫", "Mohamed Salah"),
    McAliasEntry("埃及法老", "Mohamed Salah"),
    McAliasEntry("格列兹曼", "Antoine Griezmann"),
    McAliasEntry("格子", "Antoine Griezmann"),
    McAliasEntry("B费", "Bruno Fernandes"),
    McAliasEntry("大B哥", "Bruno Fernandes"),
    McAliasEntry("魔笛", "Luka Modric"),
    McAliasEntry("莫德里奇", "Luka Modric"),
    McAliasEntry("KDB", "Kevin De Bruyne"),
    McAliasEntry("丁丁", "Kevin De Bruyne"),
    McAliasEntry("德布劳内", "Kevin De Bruyne"),
    McAliasEntry("B席", "Bernardo Silva"),
    McAliasEntry("福登", "Phil Foden"),
    McAliasEntry("太子", "Phil Foden"),
    McAliasEntry("摇子", "Jack Grealish"),
    McAliasEntry("多库", "Jeremy Doku"),
    McAliasEntry("格瓦", "Josko Gvardiol"),
    McAliasEntry("格瓦迪奥尔", "Josko Gvardiol"),
    McAliasEntry("沃克", "Kyle Walker"),
    McAliasEntry("阿克", "Nathan Ake"),
    McAliasEntry("斯通斯", "John Stones"),
    McAliasEntry("鲁本", "Ruben Dias"),
    McAliasEntry("埃德森", "Ederson"),
    McAliasEntry("罗德里", "Rodri"),
    McAliasEntry("VVD", "Virgil van Dijk"),
    McAliasEntry("范戴克", "Virgil van Dijk"),
    McAliasEntry("范迪克", "Virgil van Dijk"),
    McAliasEntry("TAA", "Trent Alexander-Arnold"),
    McAliasEntry("阿诺德", "Trent Alexander-Arnold"),
    McAliasEntry("阿利松", "Alisson"),
    McAliasEntry("若塔", "Diogo Jota"),
    McAliasEntry("努涅斯", "Darwin Nunez"),
    McAliasEntry("麦卡利斯特", "Alexis Mac Allister"),
    McAliasEntry("索博", "Dominik Szoboszlai"),
    McAliasEntry("科纳特", "Ibrahima Konate"),
    McAliasEntry("萨卡", "Bukayo Saka"),
    McAliasEntry("萨宝", "Bukayo Saka"),
    McAliasEntry("厄德高", "Martin Odegaard"),
    McAliasEntry("赖斯", "Declan Rice"),
    McAliasEntry("大米", "Declan Rice"),
    McAliasEntry("马丁内利", "Gabriel Martinelli"),
    McAliasEntry("热苏斯", "Gabriel Jesus"),
    McAliasEntry("萨利巴", "William Saliba"),
    McAliasEntry("加布里埃尔", "Gabriel Magalhaes"),
    McAliasEntry("廷贝尔", "Jurrien Timber"),
    McAliasEntry("白本", "Ben White"),
    McAliasEntry("拉亚", "David Raya"),
    McAliasEntry("若鸟", "Jorginho"),
    McAliasEntry("哈弗茨", "Kai Havertz"),
    McAliasEntry("特罗萨德", "Leandro Trossard"),
    McAliasEntry("帕尔默", "Cole Palmer"),
    McAliasEntry("泡沫", "Cole Palmer"),
    McAliasEntry("恩佐", "Enzo Fernandez"),
    McAliasEntry("凯塞多", "Moises Caicedo"),
    McAliasEntry("库库", "Marc Cucurella"),
    McAliasEntry("詹皇", "Reece James"),
    McAliasEntry("芒特", "Mason Mount"),
    McAliasEntry("斯特林", "Raheem Sterling"),
    McAliasEntry("杰克逊", "Nicolas Jackson"),
    McAliasEntry("加拉格尔", "Conor Gallagher"),
    McAliasEntry("马奎尔", "Harry Maguire"),
    McAliasEntry("航母", "Harry Maguire"),
    McAliasEntry("拉什", "Marcus Rashford"),
    McAliasEntry("拉什福德", "Marcus Rashford"),
    McAliasEntry("小麦", "Scott McTominay"),
    McAliasEntry("卢克肖", "Luke Shaw"),
    McAliasEntry("万比萨卡", "Aaron Wan-Bissaka"),
    McAliasEntry("达洛特", "Diogo Dalot"),
    McAliasEntry("胖虎", "Casemiro"),
    McAliasEntry("卡塞米罗", "Casemiro"),
    McAliasEntry("奥纳纳", "Andre Onana"),
    McAliasEntry("霍伊伦", "Rasmus Hojlund"),
    McAliasEntry("加纳乔", "Alejandro Garnacho"),
    McAliasEntry("乌加特", "Manuel Ugarte"),
    McAliasEntry("齐尔克泽", "Joshua Zirkzee"),
    McAliasEntry("利桑德罗", "Lisandro Martinez"),
    McAliasEntry("德里赫特", "Matthijs de Ligt"),
    McAliasEntry("桑乔", "Jadon Sancho"),
    McAliasEntry("青木", "Mason Greenwood"),
    McAliasEntry("安东尼", "Antony"),
    McAliasEntry("伊萨克", "Alexander Isak"),
    McAliasEntry("吉马良斯", "Bruno Guimaraes"),
    McAliasEntry("特里皮尔", "Kieran Trippier"),
    McAliasEntry("沃特金斯", "Ollie Watkins"),
    McAliasEntry("麦金", "John McGinn"),
    McAliasEntry("大马丁", "Emiliano Martinez"),
    McAliasEntry("三笘薰", "Kaoru Mitoma"),
    McAliasEntry("库杜斯", "Mohammed Kudus"),
    McAliasEntry("鲍文", "Jarrod Bowen"),
    McAliasEntry("麦迪逊", "James Maddison"),
    McAliasEntry("罗梅罗", "Cristian Romero"),
    McAliasEntry("范德文", "Micky van de Ven"),
    McAliasEntry("维卡里奥", "Guglielmo Vicario"),
    McAliasEntry("库卢", "Dejan Kulusevski"),
    McAliasEntry("贝林", "Jude Bellingham"),
    McAliasEntry("贝林厄姆", "Jude Bellingham"),
    McAliasEntry("维尼修斯", "Vinicius Junior"),
    McAliasEntry("小熊", "Vinicius Junior"),
    McAliasEntry("罗德里戈", "Rodrygo"),
    McAliasEntry("恩德里克", "Endrick"),
    McAliasEntry("居莱尔", "Arda Guler"),
    McAliasEntry("小居", "Arda Guler"),
    McAliasEntry("巴尔韦德", "Federico Valverde"),
    McAliasEntry("楚阿梅尼", "Aurelien Tchouameni"),
    McAliasEntry("琼阿梅尼", "Aurelien Tchouameni"),
    McAliasEntry("卡马文加", "Eduardo Camavinga"),
    McAliasEntry("吕迪格", "Antonio Rudiger"),
    McAliasEntry("阿拉巴", "David Alaba"),
    McAliasEntry("卡瓦哈尔", "Dani Carvajal"),
    McAliasEntry("米利唐", "Eder Militao"),
    McAliasEntry("库尔图瓦", "Thibaut Courtois"),
    McAliasEntry("卢宁", "Andriy Lunin"),
    McAliasEntry("亚马尔", "Lamine Yamal"),
    McAliasEntry("小孩", "Lamine Yamal"),
    McAliasEntry("佩德里", "Pedri"),
    McAliasEntry("加维", "Gavi"),
    McAliasEntry("巴尔德", "Alejandro Balde"),
    McAliasEntry("库巴西", "Pau Cubarsi"),
    McAliasEntry("阿劳霍", "Ronald Araujo"),
    McAliasEntry("拉菲", "Raphinha"),
    McAliasEntry("拉菲尼亚", "Raphinha"),
    McAliasEntry("费兰", "Ferran Torres"),
    McAliasEntry("费尔明", "Fermin Lopez"),
    McAliasEntry("奥尔莫", "Dani Olmo"),
    McAliasEntry("德容", "Frenkie de Jong"),
    McAliasEntry("小狮子", "Marc-Andre ter Stegen"),
    McAliasEntry("特尔施特根", "Marc-Andre ter Stegen"),
    McAliasEntry("登贝莱", "Ousmane Dembele"),
    McAliasEntry("登皇", "Ousmane Dembele"),
    McAliasEntry("维蒂尼亚", "Vitinha"),
    McAliasEntry("阿什拉夫", "Achraf Hakimi"),
    McAliasEntry("马尔基尼奥斯", "Marquinhos"),
    McAliasEntry("努诺门德斯", "Nuno Mendes"),
    McAliasEntry("巴尔科拉", "Bradley Barcola"),
    McAliasEntry("穆阿尼", "Randal Kolo Muani"),
    McAliasEntry("多纳鲁马", "Gianluigi Donnarumma"),
    McAliasEntry("钱多多", "Gianluigi Donnarumma"),
    McAliasEntry("穆勒", "Thomas Muller"),
    McAliasEntry("二娃", "Thomas Muller"),
    McAliasEntry("诺伊尔", "Manuel Neuer"),
    McAliasEntry("基米希", "Joshua Kimmich"),
    McAliasEntry("鸡哥", "Joshua Kimmich"),
    McAliasEntry("格雷茨卡", "Leon Goretzka"),
    McAliasEntry("格纳布里", "Serge Gnabry"),
    McAliasEntry("萨内", "Leroy Sane"),
    McAliasEntry("科曼", "Kingsley Coman"),
    McAliasEntry("阿方索", "Alphonso Davies"),
    McAliasEntry("于帕", "Dayot Upamecano"),
    McAliasEntry("金玟哉", "Kim Min-jae"),
    McAliasEntry("穆西亚拉", "Jamal Musiala"),
    McAliasEntry("小鹿", "Jamal Musiala"),
    McAliasEntry("小飞侠", "Arjen Robben"),
    McAliasEntry("罗本", "Arjen Robben"),
    McAliasEntry("刀疤", "Franck Ribery"),
    McAliasEntry("里贝里", "Franck Ribery"),
    McAliasEntry("小猪", "Bastian Schweinsteiger"),
    McAliasEntry("队短", "Philipp Lahm"),
    McAliasEntry("拉姆", "Philipp Lahm"),
    McAliasEntry("阿宽", "Toni Kroos"),
    McAliasEntry("托尼老师", "Toni Kroos"),
    McAliasEntry("克罗斯", "Toni Kroos"),
    McAliasEntry("罗伊斯", "Marco Reus"),
    McAliasEntry("小火箭", "Marco Reus"),
    McAliasEntry("阿德耶米", "Karim Adeyemi"),
    McAliasEntry("吉拉西", "Serhou Guirassy"),
    McAliasEntry("布兰特", "Julian Brandt"),
    McAliasEntry("科贝尔", "Gregor Kobel"),
    McAliasEntry("维尔茨", "Florian Wirtz"),
    McAliasEntry("大眼", "Florian Wirtz"),
    McAliasEntry("希克", "Patrik Schick"),
    McAliasEntry("扎卡", "Granit Xhaka"),
    McAliasEntry("格里马尔多", "Alejandro Grimaldo"),
    McAliasEntry("弗林蓬", "Jeremie Frimpong"),
    McAliasEntry("博尼法斯", "Victor Boniface"),
    McAliasEntry("奥蓬达", "Lois Openda"),
    McAliasEntry("西蒙斯", "Xavi Simons"),
    McAliasEntry("塞斯科", "Benjamin Sesko"),
    McAliasEntry("劳姆", "David Raum"),
    McAliasEntry("莱奥", "Rafael Leao"),
    McAliasEntry("懒王", "Rafael Leao"),
    McAliasEntry("特奥", "Theo Hernandez"),
    McAliasEntry("迈尼昂", "Mike Maignan"),
    McAliasEntry("托莫里", "Fikayo Tomori"),
    McAliasEntry("普利西奇", "Christian Pulisic"),
    McAliasEntry("美国队长", "Christian Pulisic"),
    McAliasEntry("奇克", "Ruben Loftus-Cheek"),
    McAliasEntry("赖因德斯", "Tijjani Reijnders"),
    McAliasEntry("卡拉布里亚", "Davide Calabria"),
    McAliasEntry("劳塔罗", "Lautaro Martinez"),
    McAliasEntry("公牛", "Lautaro Martinez"),
    McAliasEntry("巴雷拉", "Nicolo Barella"),
    McAliasEntry("恰20", "Hakan Calhanoglu"),
    McAliasEntry("邓弗里斯", "Denzel Dumfries"),
    McAliasEntry("迪马尔科", "Federico Dimarco"),
    McAliasEntry("巴斯托尼", "Alessandro Bastoni"),
    McAliasEntry("图拉姆", "Marcus Thuram"),
    McAliasEntry("索默", "Yann Sommer"),
    McAliasEntry("弗拉泰西", "Davide Frattesi"),
    McAliasEntry("泽林斯基", "Piotr Zielinski"),
    McAliasEntry("弗拉霍维奇", "Dusan Vlahovic"),
    McAliasEntry("基耶萨", "Federico Chiesa"),
    McAliasEntry("洛卡特利", "Manuel Locatelli"),
    McAliasEntry("布雷默", "Gleison Bremer"),
    McAliasEntry("什琴斯尼", "Wojciech Szczesny"),
    McAliasEntry("伊尔迪兹", "Kenan Yildiz"),
    McAliasEntry("奥斯梅恩", "Victor Osimhen"),
    McAliasEntry("K77", "Khvicha Kvaratskhelia"),
    McAliasEntry("克瓦拉", "Khvicha Kvaratskhelia"),
    McAliasEntry("卢卡库", "Romelu Lukaku"),
    McAliasEntry("小魔兽", "Romelu Lukaku"),
    McAliasEntry("麦克托米奈", "Scott McTominay"),
    McAliasEntry("波利塔诺", "Matteo Politano"),
    McAliasEntry("迪洛伦佐", "Giovanni Di Lorenzo"),
    McAliasEntry("迪巴拉", "Paulo Dybala"),
    McAliasEntry("小魔仙", "Paulo Dybala"),
    McAliasEntry("佩莱格里尼", "Lorenzo Pellegrini"),
    McAliasEntry("克里斯坦特", "Bryan Cristante"),
    McAliasEntry("曼奇尼", "Gianluca Mancini"),
    McAliasEntry("因莫比莱", "Ciro Immobile"),
    McAliasEntry("米林科维奇", "Sergej Milinkovic-Savic"),
    McAliasEntry("扎卡尼", "Mattia Zaccagni"),
    McAliasEntry("久保建英", "Takefusa Kubo"),
    McAliasEntry("奥亚萨瓦尔", "Mikel Oyarzabal"),
    McAliasEntry("尼科威廉姆斯", "Nico Williams"),
    McAliasEntry("伊纳基", "Inaki Williams"),
    McAliasEntry("奥布拉克", "Jan Oblak"),
    McAliasEntry("菲利克斯", "Joao Felix"),
    McAliasEntry("略伦特", "Marcos Llorente"),
    McAliasEntry("索尔洛特", "Alexander Sorloth"),
    McAliasEntry("德保罗", "Rodrigo De Paul"),
    McAliasEntry("苏亚雷斯", "Luis Suarez"),
    McAliasEntry("苏牙", "Luis Suarez"),
    McAliasEntry("伊布", "Zlatan Ibrahimovic"),
    McAliasEntry("大奉先", "Zlatan Ibrahimovic"),
    McAliasEntry("天使", "Angel Di Maria"),
    McAliasEntry("二弟", "Mauro Icardi"),
    McAliasEntry("哲科", "Edin Dzeko"),
    McAliasEntry("德罗巴", "Didier Drogba"),
    McAliasEntry("魔兽", "Didier Drogba"),
    McAliasEntry("埃托奥", "Samuel Eto'o"),
    McAliasEntry("猎豹", "Samuel Eto'o"),
    McAliasEntry("小罗", "Ronaldinho"),
    McAliasEntry("卡卡", "Kaka"),
    McAliasEntry("大罗", "Ronaldo Nazario"),
    McAliasEntry("外星人", "Ronaldo Nazario"),
    McAliasEntry("小白", "Andres Iniesta"),
    McAliasEntry("伊涅斯塔", "Andres Iniesta"),
    McAliasEntry("哈维", "Xavi"),
    McAliasEntry("布教授", "Sergio Busquets"),
    McAliasEntry("皮克", "Gerard Pique"),
    McAliasEntry("拉莫斯", "Sergio Ramos"),
    McAliasEntry("托雷斯", "Fernando Torres"),
    McAliasEntry("圣卡西", "Iker Casillas"),
    McAliasEntry("卡西", "Iker Casillas"),
    McAliasEntry("劳尔", "Raul"),
    McAliasEntry("大圣", "Gareth Bale"),
    McAliasEntry("贝尔", "Gareth Bale"),
    McAliasEntry("鲁尼", "Wayne Rooney"),
    McAliasEntry("小贝", "David Beckham"),
    McAliasEntry("贝克汉姆", "David Beckham"),
    McAliasEntry("杰拉德", "Steven Gerrard"),
    McAliasEntry("兰帕德", "Frank Lampard"),
    McAliasEntry("特里", "John Terry"),
    McAliasEntry("阿扎尔", "Eden Hazard"),
    McAliasEntry("扎球王", "Eden Hazard"),
    McAliasEntry("亨利", "Thierry Henry"),
    McAliasEntry("冰王子", "Dennis Bergkamp"),
    McAliasEntry("坎通纳", "Eric Cantona"),
    McAliasEntry("吉格斯", "Ryan Giggs"),
    McAliasEntry("斯科尔斯", "Paul Scholes"),
    McAliasEntry("欧文", "Michael Owen"),
    McAliasEntry("阿圭罗", "Sergio Aguero"),
    McAliasEntry("大卫席尔瓦", "David Silva"),
    McAliasEntry("亚亚图雷", "Yaya Toure"),
    McAliasEntry("博格巴", "Paul Pogba"),
    McAliasEntry("马夏尔", "Anthony Martial"),
    McAliasEntry("瓦拉内", "Raphael Varane"),
    McAliasEntry("林德洛夫", "Victor Lindelof"),
    McAliasEntry("德赫亚", "David de Gea"),
    McAliasEntry("克洛泽", "Miroslav Klose"),
    McAliasEntry("巴拉克", "Michael Ballack"),
    McAliasEntry("厄齐尔", "Mesut Ozil"),
    McAliasEntry("272", "Mesut Ozil"),
    McAliasEntry("格策", "Mario Gotze"),
    McAliasEntry("小猪", "Bastian Schweinsteiger"),
    McAliasEntry("卡瓦尼", "Edinson Cavani"),
    McAliasEntry("佩佩", "Pepe"),
    McAliasEntry("科克", "Koke"),
    McAliasEntry("巴斯克斯", "Lucas Vazquez"),
    McAliasEntry("瓜迪奥拉", "Pep Guardiola"),
    McAliasEntry("瓜帅", "Pep Guardiola"),
    McAliasEntry("穆里尼奥", "Jose Mourinho"),
    McAliasEntry("狂人", "Jose Mourinho"),
    McAliasEntry("魔力鸟", "Jose Mourinho"),
    McAliasEntry("克洛普", "Jurgen Klopp"),
    McAliasEntry("渣叔", "Jurgen Klopp"),
    McAliasEntry("安切洛蒂", "Carlo Ancelotti"),
    McAliasEntry("安胖", "Carlo Ancelotti"),
    McAliasEntry("齐达内", "Zinedine Zidane"),
    McAliasEntry("齐祖", "Zinedine Zidane"),
    McAliasEntry("弗格森", "Alex Ferguson"),
    McAliasEntry("爵爷", "Alex Ferguson"),
    McAliasEntry("温格", "Arsene Wenger"),
    McAliasEntry("教授", "Arsene Wenger"),
    McAliasEntry("孔蒂", "Antonio Conte"),
    McAliasEntry("西蒙尼", "Diego Simeone"),
    McAliasEntry("匪帅", "Diego Simeone"),
    McAliasEntry("恩里克", "Luis Enrique"),
    McAliasEntry("阿尔特塔", "Mikel Arteta"),
    McAliasEntry("塔帅", "Mikel Arteta"),
    McAliasEntry("滕哈赫", "Erik ten Hag"),
    McAliasEntry("滕嗨", "Erik ten Hag"),
    McAliasEntry("波切蒂诺", "Mauricio Pochettino"),
    McAliasEntry("波帅", "Mauricio Pochettino"),
    McAliasEntry("图赫尔", "Thomas Tuchel"),
    McAliasEntry("纳格尔斯曼", "Julian Nagelsmann"),
    McAliasEntry("弗里克", "Hansi Flick"),
    McAliasEntry("斯洛特", "Arne Slot"),
    McAliasEntry("马雷斯卡", "Enzo Maresca"),
    McAliasEntry("阿莫林", "Ruben Amorim"),
    McAliasEntry("加斯佩里尼", "Gian Piero Gasperini"),
    McAliasEntry("莫塔", "Thiago Motta"),
    McAliasEntry("法布雷加斯", "Cesc Fabregas"),
    McAliasEntry("索尔斯克亚", "Ole Gunnar Solskjaer"),
    McAliasEntry("巴萨", "FC Barcelona"),
    McAliasEntry("红蓝", "FC Barcelona"),
    McAliasEntry("皇马", "Real Madrid"),
    McAliasEntry("银河战舰", "Real Madrid"),
    McAliasEntry("曼联", "Manchester United"),
    McAliasEntry("红魔", "Manchester United"),
    McAliasEntry("曼城", "Manchester City"),
    McAliasEntry("蓝月亮", "Manchester City"),
    McAliasEntry("利物浦", "Liverpool"),
    McAliasEntry("红军", "Liverpool"),
    McAliasEntry("阿森纳", "Arsenal"),
    McAliasEntry("枪手", "Arsenal"),
    McAliasEntry("兵工厂", "Arsenal"),
    McAliasEntry("切尔西", "Chelsea"),
    McAliasEntry("蓝军", "Chelsea"),
    McAliasEntry("热刺", "Tottenham"),
    McAliasEntry("马竞", "Atletico Madrid"),
    McAliasEntry("床单军团", "Atletico Madrid"),
    McAliasEntry("拜仁", "FC Bayern Munich"),
    McAliasEntry("南大王", "FC Bayern Munich"),
    McAliasEntry("多特", "Borussia Dortmund"),
    McAliasEntry("大黄蜂", "Borussia Dortmund"),
    McAliasEntry("巴黎", "Paris Saint-Germain"),
    McAliasEntry("大巴黎", "Paris Saint-Germain"),
    McAliasEntry("PSG", "Paris Saint-Germain"),
    McAliasEntry("尤文", "Juventus"),
    McAliasEntry("斑马军团", "Juventus"),
    McAliasEntry("AC米兰", "AC Milan"),
    McAliasEntry("米兰", "AC Milan"),
    McAliasEntry("国米", "Inter Milan"),
    McAliasEntry("蓝黑", "Inter Milan"),
    McAliasEntry("那不勒斯", "SSC Napoli"),
    McAliasEntry("罗马", "AS Roma"),
    McAliasEntry("红狼", "AS Roma"),
    McAliasEntry("拉齐奥", "SS Lazio"),
    McAliasEntry("蓝鹰", "SS Lazio"),
    McAliasEntry("塞维利亚", "Sevilla"),
    McAliasEntry("瓦伦西亚", "Valencia"),
    McAliasEntry("蝙蝠", "Valencia"),
    McAliasEntry("皇家社会", "Real Sociedad"),
    McAliasEntry("皇社", "Real Sociedad"),
    McAliasEntry("毕尔巴鄂", "Athletic Bilbao"),
    McAliasEntry("毕巴", "Athletic Bilbao"),
    McAliasEntry("勒沃库森", "Bayer 04 Leverkusen"),
    McAliasEntry("药厂", "Bayer 04 Leverkusen"),
    McAliasEntry("莱比锡", "RB Leipzig"),
    McAliasEntry("红牛", "RB Leipzig"),
    McAliasEntry("波尔图", "Porto"),
    McAliasEntry("本菲卡", "Benfica"),
    McAliasEntry("阿贾克斯", "Ajax"),
    McAliasEntry("贾府", "Ajax"),
    McAliasEntry("埃因霍温", "PSV"),
    McAliasEntry("费耶诺德", "Feyenoord"),
    McAliasEntry("加拉塔萨雷", "Galatasaray"),
    McAliasEntry("费内巴切", "Fenerbahce"),
)

private data class McPositionEntry(val key: String, val text: String)

private val POSITION_WORDS: List<McPositionEntry> = listOf(
    McPositionEntry("gk", "门将 守门员 goalkeeper keeper gk"),
    McPositionEntry("df", "后卫 防守 中后卫 边后卫 defender defence defense back"),
    McPositionEntry("mf", "中场 组织 后腰 前腰 边前卫 midfielder midfield"),
    McPositionEntry("fw", "前锋 攻击手 边锋 中锋 射手 forward attacker striker winger"),
)

private val POSITION_NAME_ZH: Map<String, String> = mapOf(
    "Goalkeeper" to "门将",
    "Defender" to "后卫",
    "Midfielder" to "中场",
    "Forward" to "前锋",
    "Attacker" to "前锋",
    "Centre-Back" to "中后卫",
    "Center-Back" to "中后卫",
    "Right-Back" to "右后卫",
    "Left-Back" to "左后卫",
    "Defensive Midfield" to "后腰",
    "Central Midfield" to "中场",
    "Attacking Midfield" to "前腰",
    "Right Midfield" to "右中场",
    "Left Midfield" to "左中场",
    "Right Winger" to "右边锋",
    "Left Winger" to "左边锋",
    "Centre-Forward" to "中锋",
    "Center-Forward" to "中锋",
    "Second Striker" to "影锋",
    "Sweeper" to "清道夫",
)

private data class McLeagueEntry(val key: String, val text: String)

private val LEAGUE_WORDS: List<McLeagueEntry> = listOf(
    McLeagueEntry("laliga", "西甲 LaLiga la liga"),
    McLeagueEntry("epl", "英超 Premier League premier league"),
    McLeagueEntry("bundesliga", "德甲 Bundesliga"),
    McLeagueEntry("seriea", "意甲 Serie A"),
    McLeagueEntry("ligue1", "法甲 Ligue 1"),
    McLeagueEntry("eng2", "英冠 Championship EFL Championship"),
    McLeagueEntry("ucl", "欧冠 Champions League"),
)

private val ALIAS_MAP: Map<String, String> by lazy {
    val map = HashMap<String, String>()
    for (entry in SEARCH_ALIASES) {
        val key = compactKey(entry.key)
        if (key.isNotEmpty() && !map.containsKey(key)) {
            map[key] = entry.target
        }
    }
    map
}

private fun compactKey(text: String): String {
    return NameCatalog.nameKey(text).split(' ').joinToString("")
}

private fun hasCjk(text: String): Boolean {
    for (i in text.indices) {
        val code = text[i].code
        if (code in 0x3400..0x9fff) {
            return true
        }
    }
    return false
}

private fun isAlphaWord(word: String): Boolean {
    if (word.isEmpty()) {
        return false
    }
    for (i in word.indices) {
        val c = word[i].code
        if (!((c in 48..57) || (c in 97..122) || (c in 65..90))) {
            return false
        }
    }
    return true
}

private fun aliasTable(): Map<String, String> {
    return ALIAS_MAP
}

fun aliasTargetFor(raw: String): String {
    val key = compactKey(raw)
    if (key.isEmpty()) {
        return ""
    }
    return aliasTable()[key] ?: ""
}

fun hayHasTarget(hay: String, target: String): Boolean {
    if (target.isEmpty()) {
        return false
    }
    val parts = NameCatalog.nameKey(target).split(' ')
    var count = 0
    for (i in parts.indices) {
        if (parts[i].isNotEmpty()) {
            if (!hay.contains(parts[i])) {
                return false
            }
            count++
        }
    }
    return count > 0
}

private fun editDistance(a: String, b: String, limit: Int): Int {
    val n = a.length
    val m = b.length
    if (kotlin.math.abs(n - m) > limit) {
        return limit + 1
    }
    var prev = IntArray(m + 1) { it }
    var prev2 = IntArray(m + 1)
    for (i in 1..n) {
        val cur = IntArray(m + 1)
        cur[0] = i
        var rowMin = i
        for (j in 1..m) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            var best = prev[j] + 1
            val ins = cur[j - 1] + 1
            if (ins < best) {
                best = ins
            }
            val sub = prev[j - 1] + cost
            if (sub < best) {
                best = sub
            }
            if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                val trans = prev2[j - 2] + 1
                if (trans < best) {
                    best = trans
                }
            }
            cur[j] = best
            if (best < rowMin) {
                rowMin = best
            }
        }
        if (rowMin > limit) {
            return limit + 1
        }
        prev2 = prev
        prev = cur
    }
    return prev[m]
}

private fun isSubsequence(short: String, long: String): Boolean {
    var i = 0
    var j = 0
    while (j < long.length && i < short.length) {
        if (long[j] == short[i]) {
            i++
        }
        j++
    }
    return i == short.length
}

private fun fuzzyPieceScore(token: String, hay: String): Int {
    val words = hay.split(' ')
    val cjk = hasCjk(token)
    if (cjk) {
        val len = token.length
        if (len < 3) {
            return 0
        }
        val maxDist = if (len >= 6) 2 else 1
        val first = token[0]
        var size = len - 1
        while (size <= len + 1) {
            if (size >= 2) {
                var i = 0
                while (i + size <= hay.length) {
                    val win = hay.substring(i, i + size)
                    if (win[0] == first && hasCjk(win)) {
                        val d = editDistance(token, win, maxDist)
                        if (d <= maxDist) {
                            return 55 - d * 5
                        }
                    }
                    i++
                }
            }
            size++
        }
        return 0
    }
    val first = token.firstOrNull()
    val maxDist = if (token.length <= 6) 1 else 2
    for (i in words.indices) {
        val word = words[i]
        if (word.isEmpty() || word[0] != first) {
            continue
        }
        if (kotlin.math.abs(word.length - token.length) <= maxDist) {
            val d = editDistance(token, word, maxDist)
            if (d <= maxDist) {
                return 60 - d * 8
            }
        }
    }
    if (token.length >= 3) {
        for (i in words.indices) {
            val word = words[i]
            if (word.length > token.length && word.length <= token.length * 4 &&
                word[0] == first && isSubsequence(token, word)) {
                return 45
            }
        }
    }
    if (token.length >= 2 && token.length <= 4) {
        for (i in 0 until words.size - 1) {
            if (!isAlphaWord(words[i]) || !isAlphaWord(words[i + 1])) {
                continue
            }
            val initials = "" + words[i][0] + words[i + 1][0]
            if (i + 2 < words.size && isAlphaWord(words[i + 2])) {
                val triple = initials + words[i + 2][0]
                if (triple.lowercase() == token) {
                    return 50
                }
            }
            if (initials.lowercase() == token) {
                return 50
            }
        }
    }
    return 0
}

private fun tokenScore(token: String, hay: String, allowFuzzy: Boolean): Int {
    if (token.isEmpty()) {
        return 1
    }
    if (hay.contains(token)) {
        val words = hay.split(' ')
        for (i in words.indices) {
            if (words[i] == token) {
                return 100
            }
        }
        for (i in words.indices) {
            if (words[i].startsWith(token)) {
                return 85
            }
        }
        return 70
    }
    val target = aliasTargetFor(token)
    if (target.isNotEmpty() && hayHasTarget(hay, target)) {
        return 85
    }
    if (allowFuzzy) {
        return fuzzyPieceScore(token, hay)
    }
    return 0
}

// Returns the same fractional 0..100 score as the ArkTS version (total / hits).
fun queryMatchScore(rawQuery: String, hay: String, allowFuzzy: Boolean): Double {
    val raw = rawQuery.trim()
    if (raw.isEmpty()) {
        return 1.0
    }
    if (hay.isEmpty()) {
        return 0.0
    }
    var score = 0.0
    val wholeTarget = aliasTargetFor(raw)
    if (wholeTarget.isNotEmpty() && hayHasTarget(hay, wholeTarget)) {
        score = 96.0
    }
    val tokens = NameCatalog.nameKey(raw).split(' ')
    var total = 0.0
    var hits = 0
    var tokenFail = false
    for (i in tokens.indices) {
        val token = tokens[i]
        if (token.isEmpty()) {
            continue
        }
        val tokenScoreValue = tokenScore(token, hay, allowFuzzy)
        if (tokenScoreValue == 0) {
            tokenFail = true
            break
        }
        total += tokenScoreValue
        hits++
    }
    if (!tokenFail && hits > 0) {
        val tokenAvg = total / hits
        if (tokenAvg > score) {
            score = tokenAvg
        }
    }
    return score
}

fun positionSearchText(position: String, group: String, slot: String): String {
    val parts = mutableListOf(position, slot)
    val zh = POSITION_NAME_ZH[position]
    if (zh != null) {
        parts.add(zh)
    }
    for (i in POSITION_WORDS.indices) {
        if (POSITION_WORDS[i].key == group) {
            parts.add(POSITION_WORDS[i].text)
        }
    }
    return parts.joinToString(" ")
}

fun leagueSearchText(league: String): String {
    for (i in LEAGUE_WORDS.indices) {
        if (LEAGUE_WORDS[i].key == league) {
            return "$league ${LEAGUE_WORDS[i].text}"
        }
    }
    return league
}

fun footSearchText(foot: String): String {
    if (foot == "left") {
        return "左脚 left"
    }
    if (foot == "right") {
        return "右脚 right"
    }
    if (foot == "both") {
        return "双脚 both"
    }
    return foot
}

fun jerseySearchText(jersey: String): String {
    if (jersey.isEmpty()) {
        return ""
    }
    return "${jersey} ${jersey}号 #${jersey}"
}

package com.example.data

import com.example.model.Grade
import com.example.model.Question
import com.example.model.StageInfo
import com.example.model.Subject

object QuestionRepository {

    fun getStagesForGradeAndSubject(grade: Int, subject: Subject): List<StageInfo> {
        val stageTitles = when (subject) {
            Subject.CHINESE -> listOf("拼音字词森林", "经典诗文书院", "成语典故秘境", "课文博览殿堂", "状元冲关之巅")
            Subject.MATH -> listOf("口算数字乐园", "图形几何城堡", "趣味应用工坊", "逻辑推理迷宫", "奥数小霸王台")
            Subject.ENGLISH -> listOf("字母单词萌芽岛", "奇妙动物王国", "校园生活天地", "日常情景交际", "口语挑战之星")
        }

        return (1..5).map { levelNum ->
            StageInfo(
                grade = grade,
                subject = subject,
                levelNumber = levelNum,
                title = "第${levelNum}关：${stageTitles[levelNum - 1]}",
                description = "涵盖${Grade.entries.find { it.gradeNumber == grade }?.displayName ?: "${grade}年级"}部编版${subject.displayName}核心知识点",
                isUnlocked = levelNum == 1, // Default level 1 unlocked
                stars = 0
            )
        }
    }

    fun getQuestions(grade: Int, subject: Subject, levelNumber: Int): List<Question> {
        val all = allQuestions.filter { it.grade == grade && it.subject == subject && it.levelNumber == levelNumber }
        if (all.isNotEmpty()) return all

        // If specific level doesn't have exact match, fallback to general questions for that grade & subject
        val fallback = allQuestions.filter { it.grade == grade && it.subject == subject }
        if (fallback.isNotEmpty()) return fallback.take(5)

        // General fallback
        return allQuestions.filter { it.subject == subject }.take(5)
    }

    fun findQuestionById(id: String): Question? {
        return allQuestions.find { it.id == id }
    }

    fun getDailyChallengeQuestions(grade: Int, dateStr: String): List<Question> {
        val seed = (dateStr.hashCode() + grade * 7919).toLong()
        val rng = kotlin.random.Random(seed)

        fun pickTwoForSubject(subject: Subject): List<Question> {
            val gradeMatches = allQuestions.filter { it.grade == grade && it.subject == subject }
            val pool = if (gradeMatches.size >= 2) {
                gradeMatches
            } else {
                val others = allQuestions.filter { it.subject == subject && it.grade != grade }
                gradeMatches + others
            }
            return pool.shuffled(rng).distinctBy { it.id }.take(2)
        }

        val chinese = pickTwoForSubject(Subject.CHINESE)
        val math = pickTwoForSubject(Subject.MATH)
        val english = pickTwoForSubject(Subject.ENGLISH)

        return chinese + math + english
    }

    private val allQuestions = listOf(
        // ================= 一年级 语文 =================
        Question(
            id = "G1_CHI_L1_1",
            grade = 1,
            subject = Subject.CHINESE,
            levelNumber = 1,
            title = "古诗名句填空",
            textbookSource = "部编版语文一年级上册·课文《咏鹅》",
            questionText = "古诗《咏鹅》中，“曲项向天歌”下一句是？",
            options = listOf("白毛浮绿水", "红掌拨清波", "黄莺鸣翠柳", "春风吹又生"),
            correctOptionIndex = 0,
            hint1Knowledge = "【知识点点拨】本诗为唐代骆宾王七岁时所作，描写白鹅在水中伸长脖子歌唱嬉戏的情景。",
            hint2Clue = "【排除线索】鹅身上的羽毛是白色的，漂浮在清清的绿水上，排除选项C和D。",
            eliminatedOptionIndices = listOf(2, 3),
            hint3DetailedSolution = "【详细解析】全诗为：“鹅，鹅，鹅，曲项向天歌。白毛浮绿水，红掌拨清波。”因此答案为“白毛浮绿水”。"
        ),
        Question(
            id = "G1_CHI_L1_2",
            grade = 1,
            subject = Subject.CHINESE,
            levelNumber = 1,
            title = "汉语拼音辨析",
            textbookSource = "部编版语文一年级上册·汉语拼音单元",
            questionText = "下列拼音中，属于“整体认读音节”的是哪一个？",
            options = listOf("ba", "zhi", "ma", "ku"),
            correctOptionIndex = 1,
            hint1Knowledge = "【知识点点拨】整体认读音节不用拼读，直接读出声音，例如 zhi, chi, shi, ri, zi, ci, si 等16个。",
            hint2Clue = "【排除线索】ba (b-a) 和 ma (m-a) 都是由声母和韵母拼读出来的，不是整体认读，排除A和C。",
            eliminatedOptionIndices = listOf(0, 2),
            hint3DetailedSolution = "【详细解析】“zhi”是16个整体认读音节之一，遇到它不需要拼读直接认读发音。"
        ),
        Question(
            id = "G1_CHI_L1_3",
            grade = 1,
            subject = Subject.CHINESE,
            levelNumber = 1,
            title = "汉字笔画顺序",
            textbookSource = "部编版语文一年级上册·识字表",
            questionText = "汉字“十”的第一笔是下列哪一个笔画？",
            options = listOf("竖（丨）", "横（一）", "撇（丿）", "捺（乀）"),
            correctOptionIndex = 1,
            hint1Knowledge = "【知识点点拨】一年级基本笔顺规则口诀：“先横后竖，先撇后捺，从上到下，从左到右”。",
            hint2Clue = "【排除线索】根据“先横后竖”的规则，第一笔不可能是竖，排除A选项。",
            eliminatedOptionIndices = listOf(0, 3),
            hint3DetailedSolution = "【详细解析】“十”的笔顺是：第一笔为横（一），第二笔为竖（丨）。"
        ),
        Question(
            id = "G1_CHI_L1_4",
            grade = 1,
            subject = Subject.CHINESE,
            levelNumber = 1,
            title = "反义词小能手",
            textbookSource = "部编版语文一年级上册·《对韵歌》",
            questionText = "在部编版《对韵歌》中，“天对地，雨对风”，那么“大”对应的反义词是？",
            options = listOf("多", "小", "长", "少"),
            correctOptionIndex = 1,
            hint1Knowledge = "【知识点点拨】反义词是指意思相反或相对的词，比如：高对矮，胖对瘦，大对小。",
            hint2Clue = "【排除线索】“多”的反义词是“少”，“长”的反义词是“短”，排除A和C。",
            eliminatedOptionIndices = listOf(0, 2),
            hint3DetailedSolution = "【详细解析】“大”与“小”互为反义词，形容物体的体积或范围大小相对。"
        ),
        Question(
            id = "G1_CHI_L1_5_MULTI",
            grade = 1,
            subject = Subject.CHINESE,
            levelNumber = 1,
            title = "多音字辨析（多选）",
            textbookSource = "部编版语文一年级上册·识字加油站",
            questionText = "【多选题】下列汉字中，属于小学常见“多音字”的有哪几项？（请选出所有正确选项）",
            options = listOf("乐（lè / yuè）", "长（cháng / zhǎng）", "一（单音字）", "地（de / dì）"),
            correctOptionIndex = 0,
            isMultipleChoice = true,
            correctOptionIndices = listOf(0, 1, 3),
            hint1Knowledge = "【知识点点拨】多音字是指同一个汉字在不同语境中有两个或两个以上的读音与意义。",
            hint2Clue = "【排除线索】“一”虽然有日常声调变调，但字典标准读音为单音字yī，排除选项C。",
            eliminatedOptionIndices = listOf(2),
            hint3DetailedSolution = "【详细解析】“乐”读lè（快乐）或yuè（音乐）；“长”读cháng（长短）或zhǎng（长大）；“地”读dì（土地）或de（慢慢地）。因此选项A、B、D均为正确选项。"
        ),

        // ================= 一年级 数学 =================
        Question(
            id = "G1_MAT_L1_1",
            grade = 1,
            subject = Subject.MATH,
            levelNumber = 1,
            title = "20以内进位加法",
            textbookSource = "人教版数学一年级上册·第八单元",
            questionText = "请计算算式：8 + 7 = ？",
            options = listOf("13", "14", "15", "16"),
            correctOptionIndex = 2,
            hint1Knowledge = "【知识点点拨】利用“凑十法”：把7分成2和5，8加2凑成10，再用10加5。",
            hint2Clue = "【排除线索】8 + 2 = 10，还剩下5，所以结果肯定大于14，排除A和B。",
            eliminatedOptionIndices = listOf(0, 1),
            hint3DetailedSolution = "【详细解析】8 + 7 = 8 + 2 + 5 = 10 + 5 = 15。"
        ),
        Question(
            id = "G1_MAT_L1_2",
            grade = 1,
            subject = Subject.MATH,
            levelNumber = 1,
            title = "认识立体图形",
            textbookSource = "人教版数学一年级上册·认识图形",
            questionText = "我们平时踢的“足球”和玩的“弹珠”，在数学上属于什么立体图形？",
            options = listOf("长方体", "正方体", "圆柱体", "球体"),
            correctOptionIndex = 3,
            hint1Knowledge = "【知识点点拨】球体的特点是表面光滑，没有尖尖的角，可以向任意方向任意滚动。",
            hint2Clue = "【排除线索】长方体和正方体都有6个平平的面和8个尖角，足球不是方的，排除A和B。",
            eliminatedOptionIndices = listOf(0, 1),
            hint3DetailedSolution = "【详细解析】足球各处表面弯曲，圆滚滚的，符合数学中“球体”的定义。"
        ),
        Question(
            id = "G1_MAT_L1_3",
            grade = 1,
            subject = Subject.MATH,
            levelNumber = 1,
            title = "认识钟表整时",
            textbookSource = "人教版数学一年级上册·第七单元《认识钟表》",
            questionText = "钟表上的“分针指向12，时针指向3”，此时表示的是几时整？",
            options = listOf("12时整", "3时整", "6时整", "9时整"),
            correctOptionIndex = 1,
            hint1Knowledge = "【知识点点拨】认整时口诀：“分针长长指12，时针指几就几时”。",
            hint2Clue = "【排除线索】分针指12代表整点，时针指向3，表示的是3点钟方向，排除C和D。",
            eliminatedOptionIndices = listOf(2, 3),
            hint3DetailedSolution = "【详细解析】分针指12时是整时，时针指向3，因此读作“3时整”。"
        ),
        Question(
            id = "G1_MAT_L1_4",
            grade = 1,
            subject = Subject.MATH,
            levelNumber = 1,
            title = "找规律填数",
            textbookSource = "人教版数学一年级下册·找规律",
            questionText = "观察数字排列规律：2, 4, 6, 8, ( ? )，括号里应该填什么？",
            options = listOf("9", "10", "11", "12"),
            correctOptionIndex = 1,
            hint1Knowledge = "【知识点点拨】看前后相邻两个数字的差：4-2=2，6-4=2，8-6=2，每次递增2。",
            hint2Clue = "【排除线索】数列为双数（偶数）递增，8往后数2个单位，排除奇数9和11。",
            eliminatedOptionIndices = listOf(0, 2),
            hint3DetailedSolution = "【详细解析】规律为每次加2：8 + 2 = 10。"
        ),
        Question(
            id = "G1_MAT_L1_5_MULTI",
            grade = 1,
            subject = Subject.MATH,
            levelNumber = 1,
            title = "找加法算式（多选）",
            textbookSource = "人教版数学一年级上册·第五单元",
            questionText = "【多选题】下列算式中，计算结果正好等于 10 的有哪几项？（请选出所有正确选项）",
            options = listOf("3 + 7", "2 + 8", "4 + 5", "1 + 9"),
            correctOptionIndex = 0,
            isMultipleChoice = true,
            correctOptionIndices = listOf(0, 1, 3),
            hint1Knowledge = "【知识点点拨】10的组成口诀：“一九一九好朋友，二八二八手拉手，三七三七真亲密，四六四六一起走，五五凑成一双手”。",
            hint2Clue = "【排除线索】4 + 5 = 9，不等于10，排除选项C。",
            eliminatedOptionIndices = listOf(2),
            hint3DetailedSolution = "【详细解析】3 + 7 = 10，2 + 8 = 10，1 + 9 = 10，而 4 + 5 = 9。因此正确选项为 A、B、D。"
        ),

        // ================= 一年级 英语 =================
        Question(
            id = "G1_ENG_L1_1",
            grade = 1,
            subject = Subject.ENGLISH,
            levelNumber = 1,
            title = "日常问候语",
            textbookSource = "人教PEP版英语一年级·Unit 1 Hello!",
            questionText = "在早晨上学遇见老师时，用英语应该怎样礼貌打招呼？",
            options = listOf("Good morning!", "Good night!", "Goodbye!", "Thank you!"),
            correctOptionIndex = 0,
            hint1Knowledge = "【知识点点拨】“Morning”表示早晨，“Night”表示夜晚，“Goodbye”表示再见。",
            hint2Clue = "【排除线索】睡觉前才说“Good night”，离开时才说“Goodbye”，排除B和C。",
            eliminatedOptionIndices = listOf(1, 2),
            hint3DetailedSolution = "【详细解析】早晨见面问好使用“Good morning!”（早上好！）。"
        ),
        Question(
            id = "G1_ENG_L1_2",
            grade = 1,
            subject = Subject.ENGLISH,
            levelNumber = 1,
            title = "动物单词认知",
            textbookSource = "人教PEP版英语一年级·Unit 4 Animals",
            questionText = "英文单词“cat”指的是下列哪种可爱的小动物？",
            options = listOf("小狗", "小猫", "小鸟", "鸭子"),
            correctOptionIndex = 1,
            hint1Knowledge = "【知识点点拨】小狗是 dog，小猫是 cat，小鸟是 bird，小鸭是 duck。",
            hint2Clue = "【排除线索】声音是“喵喵叫”的宠物，小狗是dog，排除A和C。",
            eliminatedOptionIndices = listOf(0, 2),
            hint3DetailedSolution = "【详细解析】cat 的中文意思是小猫。"
        ),
        Question(
            id = "G1_ENG_L1_3",
            grade = 1,
            subject = Subject.ENGLISH,
            levelNumber = 1,
            title = "颜色单词识别",
            textbookSource = "人教PEP版英语一年级·Unit 2 Colours",
            questionText = "成熟红苹果的颜色是“红色”，红色的英文单词是？",
            options = listOf("blue", "red", "yellow", "green"),
            correctOptionIndex = 1,
            hint1Knowledge = "【知识点点拨】blue 是蓝色，yellow 是黄色，green 是绿色，red 是红色。",
            hint2Clue = "【排除线索】天空是 blue，草地是 green，排除A和D。",
            eliminatedOptionIndices = listOf(0, 3),
            hint3DetailedSolution = "【详细解析】“red”表示红色，red apple 就是红苹果。"
        ),
        Question(
            id = "G1_ENG_L1_4_MULTI",
            grade = 1,
            subject = Subject.ENGLISH,
            levelNumber = 1,
            title = "水果与食物识别（多选）",
            textbookSource = "人教PEP版英语一年级·Unit 5 Food",
            questionText = "【多选题】下列英文单词中，属于“水果（Fruits）”的有哪几项？（请选出所有正确选项）",
            options = listOf("apple（苹果）", "banana（香蕉）", "pencil（铅笔）", "orange（橙子）"),
            correctOptionIndex = 0,
            isMultipleChoice = true,
            correctOptionIndices = listOf(0, 1, 3),
            hint1Knowledge = "【知识点点拨】apple是苹果，banana是香蕉，orange是橙子，pencil是铅笔。",
            hint2Clue = "【排除线索】pencil是文具（铅笔），不能吃，排除选项C。",
            eliminatedOptionIndices = listOf(2),
            hint3DetailedSolution = "【详细解析】apple、banana 和 orange 均属于美味的水果；pencil 是铅笔文具。因此正确答案为 A、B、D。"
        ),

        // ================= 二年级 语文 =================
        Question(
            id = "G2_CHI_L1_1",
            grade = 2,
            subject = Subject.CHINESE,
            levelNumber = 1,
            title = "诗仙李白名作",
            textbookSource = "部编版语文二年级上册·古诗二首《静夜思》",
            questionText = "“举头望明月，低头思故乡”的作者被后世尊称为“诗仙”，他是谁？",
            options = listOf("杜甫", "白居易", "李白", "王维"),
            correctOptionIndex = 2,
            hint1Knowledge = "【知识点点拨】唐代诗人李白号青莲居士，被称为“诗仙”；杜甫被称为“诗圣”。",
            hint2Clue = "【排除线索】本诗写于客居旅店夜望明月怀念家乡，作者不是“诗圣”杜甫，排除A和B。",
            eliminatedOptionIndices = listOf(0, 1),
            hint3DetailedSolution = "【详细解析】《静夜思》是唐代浪漫主义诗人李白的传世名篇，李白被尊为“诗仙”。"
        ),
        Question(
            id = "G2_CHI_L1_2",
            grade = 2,
            subject = Subject.CHINESE,
            levelNumber = 1,
            title = "偏旁部首含义",
            textbookSource = "部编版语文二年级上册·语文园地",
            questionText = "带有“扌”（提手旁）的汉字（如“打、抓、提”），通常与什么有关？",
            options = listOf("眼睛的动作", "手或手臂的动作", "脚部的运动", "心理活动"),
            correctOptionIndex = 1,
            hint1Knowledge = "【知识点点拨】汉字部首表意功能：“目”字旁通常与眼睛有关，“足”字旁与脚有关，“扌”由“手”字演变而来。",
            hint2Clue = "【排除线索】“打人”、“抓东西”都是用手完成的，排除A和C。",
            eliminatedOptionIndices = listOf(0, 2),
            hint3DetailedSolution = "【详细解析】“扌”即提手旁，带有该部首的字多表示用手进行的各种动作。"
        ),

        // ================= 二年级 数学 =================
        Question(
            id = "G2_MAT_L1_1",
            grade = 2,
            subject = Subject.MATH,
            levelNumber = 1,
            title = "表内乘法口诀",
            textbookSource = "人教版数学二年级上册·乘法口诀表",
            questionText = "乘法口诀“六七（ ？）”，横线上应填的内容是？",
            options = listOf("三十六", "四十二", "四十八", "五十四"),
            correctOptionIndex = 1,
            hint1Knowledge = "【知识点点拨】6的口诀：六六三十六，六七四十二，六八四十八。",
            hint2Clue = "【排除线索】6 × 6 = 36，再加一个6是36 + 6，结果末位是2，排除A和C。",
            eliminatedOptionIndices = listOf(0, 2),
            hint3DetailedSolution = "【详细解析】六七四十二，即 6 × 7 = 42。"
        ),
        Question(
            id = "G2_MAT_L1_2",
            grade = 2,
            subject = Subject.MATH,
            levelNumber = 1,
            title = "长度单位选择",
            textbookSource = "人教版数学二年级上册·第一单元《长度单位》",
            questionText = "量学校操场跑道的长度，或者教室黑板的长，通常用什么单位？",
            options = listOf("厘米 (cm)", "毫米 (mm)", "米 (m)", "克 (g)"),
            correctOptionIndex = 2,
            hint1Knowledge = "【知识点点拨】量比较短的物体用“厘米”或“毫米”，量比较长的物体或距离用“米”。“克”是质量单位。",
            hint2Clue = "【排除线索】“克”是称重量的，尺子量橡皮才用厘米，排除A和D。",
            eliminatedOptionIndices = listOf(0, 3),
            hint3DetailedSolution = "【详细解析】黑板和跑道较长，应用较大的长度单位“米（m）”。"
        ),

        // ================= 三年级 语文 =================
        Question(
            id = "G3_CHI_L1_1",
            grade = 3,
            subject = Subject.CHINESE,
            levelNumber = 1,
            title = "经典古诗意境",
            textbookSource = "部编版语文三年级上册·课文《望天门山》",
            questionText = "“天门中断楚江开，碧水东流至此回”中描写的大江是哪一条？",
            options = listOf("黄河", "长江", "珠江", "松花江"),
            correctOptionIndex = 1,
            hint1Knowledge = "【知识点点拨】“楚江”指流经古代楚国境内的江段，也就是著名的长江。",
            hint2Clue = "【排除线索】天门山位于安徽省当涂县长江两岸，非北方河流，排除A和D。",
            eliminatedOptionIndices = listOf(0, 3),
            hint3DetailedSolution = "【详细解析】楚江即长江流经今湖北、安徽一带江段，“碧水东流”描写的正是壮阔奔腾的长江。"
        ),
        Question(
            id = "G3_CHI_L1_2",
            grade = 3,
            subject = Subject.CHINESE,
            levelNumber = 1,
            title = "寓言成语理解",
            textbookSource = "部编版语文三年级下册·寓言单元",
            questionText = "成语“掩耳盗铃”告诉我们什么道理？",
            options = listOf("做事要耳听八方", "自己欺骗自己是行不通的", "保护耳朵非常重要", "偷铃铛技巧不熟练"),
            correctOptionIndex = 1,
            hint1Knowledge = "【知识点点拨】捂住自己的耳朵去偷铃铛，以为自己听不见别人就也听不见，比喻自欺欺人。",
            hint2Clue = "【排除线索】寓言具有深刻讽刺寓意，并非字面讲医学卫生或偷窃技巧，排除C和D。",
            eliminatedOptionIndices = listOf(2, 3),
            hint3DetailedSolution = "【详细解析】“掩耳盗铃”比喻自作聪明、妄想自欺欺人，但实际上根本掩盖不了客观事实。"
        ),

        // ================= 三年级 数学 =================
        Question(
            id = "G3_MAT_L1_1",
            grade = 3,
            subject = Subject.MATH,
            levelNumber = 1,
            title = "长方形周长计算",
            textbookSource = "人教版数学三年级上册·第七单元《长方形和正方形》",
            questionText = "一个长方形花坛，长是 7 米，宽是 3 米，它的周长是多少米？",
            options = listOf("10米", "20米", "21米", "14米"),
            correctOptionIndex = 1,
            hint1Knowledge = "【知识点点拨】长方形周长公式：周长 = (长 + 宽) × 2。",
            hint2Clue = "【排除线索】长与宽之和为 7 + 3 = 10米，周长需要乘以2，排除A和C（21是面积）。",
            eliminatedOptionIndices = listOf(0, 2),
            hint3DetailedSolution = "【详细解析】周长 = (7 + 3) × 2 = 10 × 2 = 20米。"
        ),
        Question(
            id = "G3_MAT_L1_2",
            grade = 3,
            subject = Subject.MATH,
            levelNumber = 1,
            title = "面积单位进率",
            textbookSource = "人教版数学三年级下册·第五单元《面积》",
            questionText = "1 平方米等于多少平方分米？",
            options = listOf("10", "100", "1000", "10000"),
            correctOptionIndex = 1,
            hint1Knowledge = "【知识点点拨】1米 = 10分米。边长1米的正方形面积是 1米×1米 = 10分米×10分米 = 100平方分米。",
            hint2Clue = "【排除线索】面积单位是长度单位的二次方进率（10×10），不是10倍，排除A和C。",
            eliminatedOptionIndices = listOf(0, 2),
            hint3DetailedSolution = "【详细解析】因为 1m = 10dm，所以 1m² = 10dm × 10dm = 100dm²。"
        ),

        // ================= 四年级 语文 =================
        Question(
            id = "G4_CHI_L1_1",
            grade = 4,
            subject = Subject.CHINESE,
            levelNumber = 1,
            title = "宋词哲理名句",
            textbookSource = "部编版语文四年级上册·课文《题西林壁》",
            questionText = "“不识庐山真面目，只缘身在此山中”的作者是哪位文学家？",
            options = listOf("辛弃疾", "苏轼", "欧阳修", "陆游"),
            correctOptionIndex = 1,
            hint1Knowledge = "【知识点点拨】作者为北宋著名文学家、书画家、豪放派词人，“唐宋八大家”之一，号东坡居士。",
            hint2Clue = "【排除线索】西林寺位于江西庐山，题写这首诗的是东坡肉的传说创造者苏东坡，排除A和C。",
            eliminatedOptionIndices = listOf(0, 2),
            hint3DetailedSolution = "【详细解析】《题西林壁》是宋代文学家苏轼（苏东坡）游观庐山时的哲理名篇。"
        ),

        // ================= 四年级 数学 =================
        Question(
            id = "G4_MAT_L1_1",
            grade = 4,
            subject = Subject.MATH,
            levelNumber = 1,
            title = "角的分类与度数",
            textbookSource = "人教版数学四年级上册·第三单元《角的度量》",
            questionText = "平角的度数是多少度？它等于几个直角？",
            options = listOf("90度，1个直角", "180度，2个直角", "360度，4个直角", "270度，3个直角"),
            correctOptionIndex = 1,
            hint1Knowledge = "【知识点点拨】直角是90°，平角是180°，周角是360°。",
            hint2Clue = "【排除线索】一条射线绕它的端点旋转半周形成平角，180° ÷ 90° = 2，排除A和C。",
            eliminatedOptionIndices = listOf(0, 2),
            hint3DetailedSolution = "【详细解析】平角是180度，刚好等于两个90度的直角相加。"
        ),

        // ================= 五年级 语文 =================
        Question(
            id = "G5_CHI_L1_1",
            grade = 5,
            subject = Subject.CHINESE,
            levelNumber = 1,
            title = "爱国诗篇名句",
            textbookSource = "部编版语文五年级上册·古诗三首《示儿》",
            questionText = "“王师北定中原日，家祭无忘告乃翁”表达了诗人陆游怎样的心愿？",
            options = listOf("希望家人富贵安康", "渴望祖国统一的强烈爱国之情", "期待朝廷封赏官职", "喜爱游山玩水"),
            correctOptionIndex = 1,
            hint1Knowledge = "【知识点点拨】南宋爱国诗人陆游临终前嘱咐儿子：等朝廷军队收复失地统一中原的那一天，祭祀时千万别忘了告诉父亲。",
            hint2Clue = "【排除线索】全诗核心围绕“北定中原”与“九州同”，反映国家命运，非个人名利，排除A和C。",
            eliminatedOptionIndices = listOf(0, 2),
            hint3DetailedSolution = "【详细解析】这首诗是陆游的绝笔，字字句句饱含对抗金收复失地、国家重归统一的无尽渴望与赤子深情。"
        ),

        // ================= 五年级 数学 =================
        Question(
            id = "G5_MAT_L1_1",
            grade = 5,
            subject = Subject.MATH,
            levelNumber = 1,
            title = "简易方程求解",
            textbookSource = "人教版数学五年级上册·第五单元《简易方程》",
            questionText = "解方程：3x + 15 = 45，那么 x 的值是多少？",
            options = listOf("5", "10", "15", "20"),
            correctOptionIndex = 1,
            hint1Knowledge = "【知识点点拨】利用等式性质：方程两边同时减去15，得 3x = 30；再两边同时除以3。",
            hint2Clue = "【排除线索】45 - 15 = 30，3个x等于30，x肯定是两位数，排除A。",
            eliminatedOptionIndices = listOf(0, 3),
            hint3DetailedSolution = "【详细解析】3x = 45 - 15 = 30，x = 30 ÷ 3 = 10。"
        ),

        // ================= 六年级 语文 =================
        Question(
            id = "G6_CHI_L1_1",
            grade = 6,
            subject = Subject.CHINESE,
            levelNumber = 1,
            title = "古典文言名篇",
            textbookSource = "部编版语文六年级上册·《伯牙鼓琴》",
            questionText = "成语“高山流水”源于部编版哪篇文言文课文，用来比喻知音难觅？",
            options = listOf("《学弈》", "《两小儿辩日》", "《伯牙鼓琴》", "《书戴嵩画牛》"),
            correctOptionIndex = 2,
            hint1Knowledge = "【知识点点拨】伯牙善于弹琴，钟子期善于听琴。伯牙志在高山，钟子期曰：“巍巍乎若太山！”志在流水，曰：“洋洋乎若江河！”",
            hint2Clue = "【排除线索】与弹琴（鼓琴）、知音相关的故事，非下围棋（学弈）或讨论太阳远近，排除A和B。",
            eliminatedOptionIndices = listOf(0, 1),
            hint3DetailedSolution = "【详细解析】《伯牙鼓琴》记载了俞伯牙与钟子期之间真挚纯粹的知音情谊，“高山流水”由此成为知音的代名词。"
        ),

        // ================= 六年级 数学 =================
        Question(
            id = "G6_MAT_L1_1",
            grade = 6,
            subject = Subject.MATH,
            levelNumber = 1,
            title = "圆的周长与面积",
            textbookSource = "人教版数学六年级上册·第五单元《圆》",
            questionText = "已知一个圆的半径 r = 2 厘米，若圆周率 π 取 3.14，它的面积是多少平方厘米？",
            options = listOf("6.28", "12.56", "18.84", "25.12"),
            correctOptionIndex = 1,
            hint1Knowledge = "【知识点点拨】圆的面积公式：S = πr²。半径的平方是 2 × 2 = 4。",
            hint2Clue = "【排除线索】6.28 是周长公式 2πr 的结果，面积需要算 r² = 4，4 × 3.14 尾数是6，排除A和C。",
            eliminatedOptionIndices = listOf(0, 2),
            hint3DetailedSolution = "【详细解析】S = π × r² = 3.14 × (2 × 2) = 3.14 × 4 = 12.56平方厘米。"
        ),

        // ================= 高年级 英语 =================
        Question(
            id = "G5_ENG_L1_1",
            grade = 5,
            subject = Subject.ENGLISH,
            levelNumber = 1,
            title = "形容词比较级",
            textbookSource = "人教PEP版英语六年级上册·Unit 1 How tall are you?",
            questionText = "长颈鹿比小鹿高，英文表达：“The giraffe is ( ? ) than the deer.”",
            options = listOf("tall", "taller", "tallest", "short"),
            correctOptionIndex = 1,
            hint1Knowledge = "【知识点点拨】两者比较且后面有“than”（比…）时，形容词要用比较级（一般在词尾加 -er）。",
            hint2Clue = "【排除线索】原级是tall，最高级是tallest。句子中有标志词“than”，排除A和C。",
            eliminatedOptionIndices = listOf(0, 2),
            hint3DetailedSolution = "【详细解析】比较级结构：形容词比较级 + than。tall 的比较级是 taller。"
        )
    )
}

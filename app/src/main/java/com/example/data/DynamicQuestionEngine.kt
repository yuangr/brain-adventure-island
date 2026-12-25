package com.example.data

import com.example.model.Question
import com.example.model.Subject
import kotlin.random.Random

/**
 * Generates dynamic, parameterized practice questions across Kindergarten (grade 0) and Grades 1-6
 * for MATH, CHINESE, and ENGLISH so kids can drill endlessly without memorizing fixed answers.
 */
object DynamicQuestionEngine {

    private data class WordEntry(val en: String, val zh: String, val category: String)

    private val antonymBank: Map<Int, List<Pair<String, String>>> = mapOf(
        0 to listOf("大" to "小", "上" to "下", "多" to "少", "高" to "矮", "长" to "短", "冷" to "热", "早" to "晚", "白" to "黑", "甜" to "苦", "快" to "慢"),
        1 to listOf("前" to "后", "左" to "右", "东" to "西", "开" to "关", "远" to "近", "真" to "假", "轻" to "重", "粗" to "细", "新" to "旧", "暗" to "明"),
        2 to listOf("开心" to "难过", "仔细" to "马虎", "安静" to "热闹", "勇敢" to "胆小", "简单" to "困难", "温暖" to "寒冷", "朋友" to "敌人", "美丽" to "丑陋"),
        3 to listOf("炎热" to "凉爽", "湿润" to "干燥", "平坦" to "崎岖", "整齐" to "凌乱", "谦虚" to "骄傲", "普通" to "特别", "保护" to "破坏", "节省" to "浪费"),
        4 to listOf("宽阔" to "狭窄", "温和" to "暴躁", "坚持" to "放弃", "敏捷" to "迟钝", "清楚" to "模糊", "允许" to "禁止", "茂密" to "稀疏", "赞扬" to "批评"),
        5 to listOf("精致" to "粗糙", "慷慨" to "吝啬", "和平" to "战争", "镇定" to "慌张", "珍惜" to "糟蹋", "复杂" to "单一", "熟悉" to "陌生", "辉煌" to "暗淡"),
        6 to listOf("巍峨" to "低矮", "严谨" to "松散", "悠扬" to "刺耳", "璀璨" to "黯淡", "果断" to "犹豫", "朴素" to "奢华", "凝聚" to "涣散", "屹立" to "倒塌")
    )

    private val measureWordBank: List<Triple<String, String, String>> = listOf(
        Triple("小猫", "只", "动物常用“只”"),
        Triple("白云", "朵", "花朵、云朵常用“朵”"),
        Triple("小河", "条", "细长的东西常用“条”"),
        Triple("大山", "座", "高大稳固的物体常用“座”"),
        Triple("图书", "本", "装订成册的书常用“本”"),
        Triple("苹果", "个", "水果个头常用“个”"),
        Triple("铅笔", "支", "细长笔类常用“支”"),
        Triple("轮船", "艘", "大船常用“艘”"),
        Triple("图画", "幅", "展开的画常用“幅”"),
        Triple("大树", "棵", "植物树木常用“棵”"),
        Triple("汽车", "辆", "带轮交通工具常用“辆”"),
        Triple("星星", "颗", "小而圆亮的东西常用“颗”"),
        Triple("鱼儿", "条", "鱼和河流常用“条”"),
        Triple("蝴蝶", "只", "昆虫小动物常用“只”"),
        Triple("鲜花", "朵", "花儿常用“朵”"),
        Triple("雨伞", "把", "有把手的用具常用“把”")
    )

    private val animalSoundBank: List<Pair<String, String>> = listOf(
        "小猫" to "喵喵", "小狗" to "汪汪", "小鸭" to "嘎嘎", "青蛙" to "呱呱",
        "公鸡" to "喔喔", "小羊" to "咩咩", "老牛" to "哞哞", "小鸟" to "叽叽"
    )

    private val idiomBank: List<Pair<String, String>> = listOf(
        "画蛇添足" to "做了多余的事，反而把事情弄糟",
        "守株待兔" to "不愿努力，只想碰运气",
        "亡羊补牢" to "出了错及时补救，还不算晚",
        "掩耳盗铃" to "自己欺骗自己",
        "刻舟求剑" to "不懂得根据变化灵活办事",
        "井底之蛙" to "见识短浅的人",
        "拔苗助长" to "急于求成，反而坏事",
        "叶公好龙" to "表面喜欢，其实并不是真喜欢"
    )

    private val vocabBank: Map<Int, List<WordEntry>> = mapOf(
        0 to listOf(
            WordEntry("cat", "小猫", "动物"), WordEntry("dog", "小狗", "动物"), WordEntry("pig", "小猪", "动物"),
            WordEntry("duck", "小鸭", "动物"), WordEntry("bird", "小鸟", "动物"), WordEntry("fish", "小鱼", "动物"),
            WordEntry("red", "红色", "颜色"), WordEntry("blue", "蓝色", "颜色"), WordEntry("yellow", "黄色", "颜色"),
            WordEntry("green", "绿色", "颜色"), WordEntry("white", "白色", "颜色"), WordEntry("apple", "苹果", "水果"),
            WordEntry("banana", "香蕉", "水果"), WordEntry("pear", "梨子", "水果"), WordEntry("sun", "太阳", "自然"),
            WordEntry("book", "书本", "文具")
        ),
        1 to listOf(
            WordEntry("rabbit", "兔子", "动物"), WordEntry("monkey", "猴子", "动物"), WordEntry("panda", "熊猫", "动物"),
            WordEntry("pencil", "铅笔", "文具"), WordEntry("ruler", "尺子", "文具"), WordEntry("bag", "书包", "文具"),
            WordEntry("orange", "橙子", "水果"), WordEntry("milk", "牛奶", "食物"), WordEntry("water", "水", "饮品"),
            WordEntry("black", "黑色", "颜色"), WordEntry("pink", "粉色", "颜色"), WordEntry("star", "星星", "自然")
        ),
        2 to listOf(
            WordEntry("tiger", "老虎", "动物"), WordEntry("lion", "狮子", "动物"), WordEntry("elephant", "大象", "动物"),
            WordEntry("happy", "开心的", "形容词"), WordEntry("tall", "高的", "形容词"), WordEntry("short", "矮的", "形容词"),
            WordEntry("window", "窗户", "校园"), WordEntry("door", "门", "校园"), WordEntry("chair", "椅子", "校园"),
            WordEntry("family", "家庭", "生活"), WordEntry("sister", "姐妹", "家庭"), WordEntry("brother", "兄弟", "家庭")
        ),
        3 to listOf(
            WordEntry("school", "学校", "地点"), WordEntry("China", "中国", "国家"), WordEntry("friend", "朋友", "人物"),
            WordEntry("teacher", "老师", "职业"), WordEntry("student", "学生", "人物"), WordEntry("grape", "葡萄", "水果"),
            WordEntry("watermelon", "西瓜", "水果"), WordEntry("thirteen", "十三", "数字"), WordEntry("fifteen", "十五", "数字"),
            WordEntry("under", "在……下面", "方位"), WordEntry("behind", "在……后面", "方位"), WordEntry("desk", "书桌", "校园")
        ),
        4 to listOf(
            WordEntry("library", "图书馆", "地点"), WordEntry("playground", "操场", "地点"), WordEntry("classroom", "教室", "地点"),
            WordEntry("breakfast", "早餐", "三餐"), WordEntry("dinner", "晚餐", "三餐"), WordEntry("cloudy", "多云的", "天气"),
            WordEntry("sunny", "晴朗的", "天气"), WordEntry("rainy", "下雨的", "天气"), WordEntry("snowy", "下雪的", "天气"),
            WordEntry("carrot", "胡萝卜", "蔬菜"), WordEntry("potato", "土豆", "蔬菜"), WordEntry("tomato", "西红柿", "蔬菜")
        ),
        5 to listOf(
            WordEntry("science", "科学", "学科"), WordEntry("autumn", "秋天", "季节"), WordEntry("spring", "春天", "季节"),
            WordEntry("summer", "夏天", "季节"), WordEntry("winter", "冬天", "季节"), WordEntry("clever", "聪明的", "品质"),
            WordEntry("polite", "有礼貌的", "品质"), WordEntry("quiet", "安静的", "品质"), WordEntry("bridge", "桥梁", "景物"),
            WordEntry("mountain", "高山", "景物"), WordEntry("October", "十月", "月份"), WordEntry("March", "三月", "月份")
        ),
        6 to listOf(
            WordEntry("hospital", "医院", "地点"), WordEntry("museum", "博物馆", "地点"), WordEntry("cinema", "电影院", "地点"),
            WordEntry("journey", "旅行", "活动"), WordEntry("scientist", "科学家", "职业"), WordEntry("pilot", "飞行员", "职业"),
            WordEntry("coach", "教练", "职业"), WordEntry("yesterday", "昨天", "时间"), WordEntry("tomorrow", "明天", "时间"),
            WordEntry("dictionary", "词典", "学习"), WordEntry("postcard", "明信片", "物品"), WordEntry("subway", "地铁", "交通")
        )
    )

    fun generateMathQuestion(
        grade: Int,
        index: Int = 0,
        rng: Random = Random
    ): Question {
        val g = grade.coerceIn(0, 6)
        val ts = System.nanoTime()
        return when (g) {
            0 -> generateKindergartenMath(index, ts, rng)
            1 -> generateGrade1Math(index, ts, rng)
            2 -> generateGrade2Math(index, ts, rng)
            3 -> generateGrade3Math(index, ts, rng)
            4 -> generateGrade4Math(index, ts, rng)
            5 -> generateGrade5Math(index, ts, rng)
            else -> generateGrade6Math(index, ts, rng)
        }
    }

    fun generateChineseQuestion(
        grade: Int,
        index: Int = 0,
        rng: Random = Random,
        levelNumber: Int = 1,
        idPrefix: String = "DYN_CHI"
    ): Question {
        val g = grade.coerceIn(0, 6)
        val ts = System.nanoTime()
        val id = "${idPrefix}_G${g}_L${levelNumber}_${index}_${ts}_${rng.nextInt(1000)}"
        val mode = if (g == 0) index % 3 else if (g >= 3) index % 3 else index % 2

        return when {
            g == 0 && mode == 0 -> {
                val (animal, sound) = animalSoundBank.random(rng)
                val pool = animalSoundBank.map { it.second }.distinct()
                val (opts, cIdx) = buildChoiceOptions(sound, pool, rng)
                val elim = (0..3).filter { it != cIdx }.take(2)
                Question(
                    id = id, grade = 0, subject = Subject.CHINESE, levelNumber = levelNumber,
                    title = "动物叫声小游戏", textbookSource = "幼儿园动态启蒙 · 认知",
                    questionText = "听一听，“${animal}”会发出怎样的叫声呢？",
                    options = opts, correctOptionIndex = cIdx,
                    hint1Knowledge = "回想一下绘本或动物园里${animal}的声音。",
                    hint2Clue = "可以先把不像${animal}的叫声排除掉。",
                    eliminatedOptionIndices = elim,
                    hint3DetailedSolution = "${animal}会“$sound”地叫！"
                )
            }
            g >= 3 && mode == 2 -> {
                val (idiom, meaning) = idiomBank.random(rng)
                val pool = idiomBank.map { it.first }
                val (opts, cIdx) = buildChoiceOptions(idiom, pool, rng)
                val elim = (0..3).filter { it != cIdx }.take(2)
                Question(
                    id = id, grade = g, subject = Subject.CHINESE, levelNumber = levelNumber,
                    title = "成语意义辨析", textbookSource = "动态扩充题库 · 成语积累",
                    questionText = "“$meaning”形容的是下面哪个成语？",
                    options = opts, correctOptionIndex = cIdx,
                    hint1Knowledge = "先理解每个成语里的故事主角与寓意。",
                    hint2Clue = "注意区分故事寓意与题干是否一致。",
                    eliminatedOptionIndices = elim,
                    hint3DetailedSolution = "“$idiom”的意思正是：$meaning。"
                )
            }
            mode == 1 -> {
                val (noun, unit, tip) = measureWordBank.random(rng)
                val pool = measureWordBank.map { it.second }.distinct()
                val (opts, cIdx) = buildChoiceOptions(unit, pool, rng)
                val elim = (0..3).filter { it != cIdx }.take(2)
                Question(
                    id = id, grade = g, subject = Subject.CHINESE, levelNumber = levelNumber,
                    title = "量词巧搭配", textbookSource = if (g == 0) "幼儿园动态启蒙 · 语言" else "动态扩充题库 · 词语搭配",
                    questionText = "填上最合适的量词：一（ ？ ）$noun",
                    options = opts, correctOptionIndex = cIdx,
                    hint1Knowledge = tip,
                    hint2Clue = "大声把每个选项放进“一( )${noun}”读一遍，看看哪个最顺口。",
                    eliminatedOptionIndices = elim,
                    hint3DetailedSolution = "正确搭配是：一${unit}${noun}。"
                )
            }
            else -> {
                val pairs = antonymBank[g] ?: antonymBank[1]!!
                val picked = pairs.random(rng)
                val flip = rng.nextBoolean()
                val word = if (flip) picked.first else picked.second
                val answer = if (flip) picked.second else picked.first
                val allWords = pairs.flatMap { listOf(it.first, it.second) }.distinct().filter { it != word }
                val (opts, cIdx) = buildChoiceOptions(answer, allWords, rng)
                val elim = (0..3).filter { it != cIdx }.take(2)
                Question(
                    id = id, grade = g, subject = Subject.CHINESE, levelNumber = levelNumber,
                    title = "反义词小挑战", textbookSource = if (g == 0) "幼儿园动态启蒙 · 识字" else "动态扩充题库 · 反义词",
                    questionText = "“$word”的反义词（意思相反的词）是哪一个？",
                    options = opts, correctOptionIndex = cIdx,
                    hint1Knowledge = "反义词是指意义相反或相对的一对词语。",
                    hint2Clue = "可以先想象“$word”的对立面是什么状态。",
                    eliminatedOptionIndices = elim,
                    hint3DetailedSolution = "“$word”的反义词是“$answer”。"
                )
            }
        }
    }

    fun generateEnglishQuestion(
        grade: Int,
        index: Int = 0,
        rng: Random = Random,
        levelNumber: Int = 1,
        idPrefix: String = "DYN_ENG"
    ): Question {
        val g = grade.coerceIn(0, 6)
        val ts = System.nanoTime()
        val id = "${idPrefix}_G${g}_L${levelNumber}_${index}_${ts}_${rng.nextInt(1000)}"
        val list = vocabBank[g] ?: vocabBank[1]!!
        val target = list.random(rng)
        val useEnToZh = index % 2 == 0
        val categoryFallback = vocabBank.values.flatten()

        return if (useEnToZh) {
            val pool = (list.map { it.zh } + categoryFallback.map { it.zh }).distinct()
            val (opts, cIdx) = buildChoiceOptions(target.zh, pool, rng)
            val elim = (0..3).filter { it != cIdx }.take(2)
            Question(
                id = id, grade = g, subject = Subject.ENGLISH, levelNumber = levelNumber,
                title = "词汇快记（英→中）", textbookSource = if (g == 0) "幼儿园动态英语 · 启蒙词汇" else "动态扩充题库 · 核心词汇",
                questionText = "英文单词 “${target.en}” 的中文意思是？",
                options = opts, correctOptionIndex = cIdx,
                hint1Knowledge = "这个词属于「${target.category}」类常见词汇。",
                hint2Clue = "可以先回忆单词开头字母“${target.en.first()}”的常见发音联想。",
                eliminatedOptionIndices = elim,
                hint3DetailedSolution = "“${target.en}”的意思是“${target.zh}”。"
            )
        } else {
            val pool = (list.map { it.en } + categoryFallback.map { it.en }).distinct()
            val (opts, cIdx) = buildChoiceOptions(target.en, pool, rng)
            val elim = (0..3).filter { it != cIdx }.take(2)
            Question(
                id = id, grade = g, subject = Subject.ENGLISH, levelNumber = levelNumber,
                title = "词汇快记（中→英）", textbookSource = if (g == 0) "幼儿园动态英语 · 启蒙词汇" else "动态扩充题库 · 核心词汇",
                questionText = "“${target.zh}” 用英语怎么说？",
                options = opts, correctOptionIndex = cIdx,
                hint1Knowledge = "提示：它是一个「${target.category}」相关的单词。",
                hint2Clue = "这个英语单词以字母 “${target.en.first()}” 开头。",
                eliminatedOptionIndices = elim,
                hint3DetailedSolution = "“${target.zh}”对应的英语是 “${target.en}”。"
            )
        }
    }

    fun generateUnlimitedPracticeSet(
        grade: Int,
        subject: Subject,
        count: Int = 5,
        rng: Random = Random
    ): List<Question> {
        val g = grade.coerceIn(0, 6)
        return (0 until count).map { idx ->
            when (subject) {
                Subject.MATH -> generateMathQuestion(g, idx, rng)
                Subject.CHINESE -> generateChineseQuestion(g, idx, rng)
                Subject.ENGLISH -> generateEnglishQuestion(g, idx, rng)
            }
        }
    }

    fun generateStageSupplement(
        grade: Int,
        subject: Subject,
        levelNumber: Int,
        existing: List<Question>,
        minCount: Int = 5,
        rng: Random = Random
    ): List<Question> {
        if (existing.size >= minCount) return existing
        val result = existing.toMutableList()
        val seenTexts = existing.map { it.questionText.trim() }.toMutableSet()
        var attempts = 0
        var idx = existing.size
        while (result.size < minCount && attempts < 24) {
            attempts++
            val candidate = when (subject) {
                Subject.MATH -> generateMathQuestion(grade, idx, rng).copy(levelNumber = levelNumber)
                Subject.CHINESE -> generateChineseQuestion(grade, idx, rng, levelNumber = levelNumber, idPrefix = "SUP_CHI")
                Subject.ENGLISH -> generateEnglishQuestion(grade, idx, rng, levelNumber = levelNumber, idPrefix = "SUP_ENG")
            }
            if (seenTexts.add(candidate.questionText.trim())) {
                result.add(candidate)
                idx++
            }
        }
        return result
    }

    private fun buildChoiceOptions(
        correct: String,
        pool: List<String>,
        rng: Random
    ): Pair<List<String>, Int> {
        val distractors = pool.filter { it != correct && it.isNotBlank() }.distinct().shuffled(rng).take(3)
        val combined = (listOf(correct) + distractors).toMutableList()
        var padIdx = 1
        while (combined.size < 4) {
            val fallback = "其他选项$padIdx"
            if (!combined.contains(fallback)) combined.add(fallback)
            padIdx++
        }
        val shuffled = combined.shuffled(rng)
        return shuffled to shuffled.indexOf(correct).coerceAtLeast(0)
    }

    private fun generateKindergartenMath(idx: Int, ts: Long, rng: Random): Question {
        return when (idx % 3) {
            0 -> {
                val (emoji, noun) = listOf("🍎" to "个苹果", "⭐" to "颗星星", "🐥" to "只小鸡", "🍬" to "颗糖果", "🌸" to "朵小花").random(rng)
                val count = rng.nextInt(2, 9)
                val row = List(count) { emoji }.joinToString(" ")
                val (opts, cIdx) = buildIntOptions(count, rng, spread = 4)
                buildMathQuestion(
                    id = "DYN_M0_${idx}_$ts",
                    grade = 0,
                    title = "幼儿园 · 趣味数数",
                    source = "幼儿园动态启蒙 · 10以内数数",
                    questionText = "用小手指点一点，一共有几$noun？\n$row",
                    options = opts,
                    correctIdx = cIdx,
                    hint1 = "从左往右一个一个数，数完一个记住它。",
                    hint2 = "数量比 ${count - 1} 多一个，比 ${count + 1} 少一个。",
                    hint3 = "一个一个数，一共有 $count $noun！"
                )
            }
            1 -> {
                val a = rng.nextInt(1, 5)
                val b = rng.nextInt(1, 5)
                val ans = a + b
                val (opts, cIdx) = buildIntOptions(ans, rng, spread = 4)
                buildMathQuestion(
                    id = "DYN_M0_${idx}_$ts",
                    grade = 0,
                    title = "幼儿园 · 简单加法",
                    source = "幼儿园动态启蒙 · 10以内加法",
                    questionText = "桌上有 $a 块小积木，妈妈又拿来 $b 块，合起来有几块？",
                    options = opts,
                    correctIdx = cIdx,
                    hint1 = "伸出小手指，一边 $a 根，一边 $b 根，合起来数一数。",
                    hint2 = "从 $a 开始往后数 $b 下。",
                    hint3 = "$a + $b = $ans（块）！"
                )
            }
            else -> {
                val ans = rng.nextInt(1, 5)
                val take = rng.nextInt(1, 4)
                val start = ans + take
                val (opts, cIdx) = buildIntOptions(ans, rng, spread = 4)
                buildMathQuestion(
                    id = "DYN_M0_${idx}_$ts",
                    grade = 0,
                    title = "幼儿园 · 简单减法",
                    source = "幼儿园动态启蒙 · 10以内减法",
                    questionText = "盘子里有 $start 颗草莓，吃掉 $take 颗后，还剩几颗？",
                    options = opts,
                    correctIdx = cIdx,
                    hint1 = "吃掉就是变少了，用 $start 减去 $take。",
                    hint2 = "伸出 $start 根手指，收起 $take 根看看还剩几根。",
                    hint3 = "$start - $take = $ans（颗）！"
                )
            }
        }
    }

    private fun buildIntOptions(answer: Int, rng: Random, spread: Int = 12): Pair<List<String>, Int> {
        val set = linkedSetOf(answer)
        val deltas = listOf(-10, -5, -4, -3, -2, -1, 1, 2, 3, 4, 5, 10)
        var attempts = 0
        while (set.size < 4 && attempts < 40) {
            attempts++
            val delta = deltas[rng.nextInt(deltas.size)]
            val candidate = (answer + delta).coerceAtLeast(1)
            set.add(candidate)
        }
        var extra = 1
        while (set.size < 4) {
            set.add((answer + spread + extra).coerceAtLeast(1))
            extra++
        }
        val list = set.map { it.toString() }.shuffled(rng)
        return list to list.indexOf(answer.toString())
    }

    private fun buildMathQuestion(
        id: String,
        grade: Int,
        title: String,
        source: String,
        questionText: String,
        options: List<String>,
        correctIdx: Int,
        hint1: String,
        hint2: String,
        hint3: String
    ): Question {
        val elim = (0 until options.size).filter { it != correctIdx }.take(2)
        return Question(
            id = id,
            grade = grade,
            subject = Subject.MATH,
            levelNumber = 1,
            title = title,
            textbookSource = source,
            questionText = questionText,
            options = options,
            correctOptionIndex = correctIdx,
            hint1Knowledge = hint1,
            hint2Clue = hint2,
            eliminatedOptionIndices = elim,
            hint3DetailedSolution = hint3
        )
    }

    private fun generateGrade1Math(idx: Int, ts: Long, rng: Random): Question {
        return when (idx % 3) {
            0 -> {
                val a = rng.nextInt(14, 48)
                val b = rng.nextInt(5, 29)
                val ans = a + b
                val (opts, cIdx) = buildIntOptions(ans, rng)
                buildMathQuestion(
                    id = "DYN_M1_${idx}_$ts",
                    grade = 1,
                    title = "一年级 · 进位加法",
                    source = "动态无限练 · 100以内加法",
                    questionText = "计算算式：$a + $b = ？",
                    options = opts,
                    correctIdx = cIdx,
                    hint1 = "相同数位对齐，从个位加起，满十向十位进 1。",
                    hint2 = "个位 ${a % 10} + ${b % 10} 的尾数是 ${ans % 10}。",
                    hint3 = "$a + $b = $ans。"
                )
            }
            1 -> {
                val sub = rng.nextInt(6, 19)
                val ans = rng.nextInt(9, 32)
                val big = sub + ans
                val (opts, cIdx) = buildIntOptions(ans, rng)
                buildMathQuestion(
                    id = "DYN_M1_${idx}_$ts",
                    grade = 1,
                    title = "一年级 · 退位减法",
                    source = "动态无限练 · 减法应用",
                    questionText = "果园有 $big 个苹果，摘走 $sub 个后还剩几个？",
                    options = opts,
                    correctIdx = cIdx,
                    hint1 = "求“还剩多少”，用总数减去摘走的个数。",
                    hint2 = "想加法算减法：$sub + ( ？ ) = $big。",
                    hint3 = "$big - $sub = $ans（个）。"
                )
            }
            else -> {
                val yuan = rng.nextInt(2, 9)
                val jiao = rng.nextInt(1, 9)
                val ans = yuan * 10 + jiao
                val (opts, cIdx) = buildIntOptions(ans, rng)
                buildMathQuestion(
                    id = "DYN_M1_${idx}_$ts",
                    grade = 1,
                    title = "一年级 · 认识人民币",
                    source = "动态无限练 · 单位换算",
                    questionText = "${yuan}元${jiao}角 一共等于多少角？",
                    options = opts,
                    correctIdx = cIdx,
                    hint1 = "记住人民币换算：1 元 = 10 角。",
                    hint2 = "${yuan}元就是 ${yuan * 10} 角，再加上 ${jiao} 角。",
                    hint3 = "$yuan × 10 + $jiao = $ans（角）。"
                )
            }
        }
    }

    private fun generateGrade2Math(idx: Int, ts: Long, rng: Random): Question {
        return when (idx % 3) {
            0 -> {
                val a = rng.nextInt(3, 10)
                val b = rng.nextInt(3, 10)
                val ans = a * b
                val (opts, cIdx) = buildIntOptions(ans, rng)
                buildMathQuestion(
                    id = "DYN_M2_${idx}_$ts",
                    grade = 2,
                    title = "二年级 · 表内乘法",
                    source = "动态无限练 · 乘法口诀",
                    questionText = "每盒有 $b 支彩笔，$a 盒一共有多少支彩笔？",
                    options = opts,
                    correctIdx = cIdx,
                    hint1 = "求几个相同加数的和，可以用乘法计算。",
                    hint2 = "想一想乘法口诀：$a × $b，个位数字是 ${ans % 10}。",
                    hint3 = "$a × $b = $ans（支）。"
                )
            }
            1 -> {
                val b = rng.nextInt(2, 10)
                val q = rng.nextInt(3, 10)
                val a = b * q
                val (opts, cIdx) = buildIntOptions(q, rng)
                buildMathQuestion(
                    id = "DYN_M2_${idx}_$ts",
                    grade = 2,
                    title = "二年级 · 平均分与除法",
                    source = "动态无限练 · 用口诀求商",
                    questionText = "把 $a 颗糖平均分给 $b 个小朋友，每人分得几颗？",
                    options = opts,
                    correctIdx = cIdx,
                    hint1 = "平均分配的问题用除法：总数 ÷ 份数 = 每份数。",
                    hint2 = "想口诀：( ？ ) × $b = $a。",
                    hint3 = "$a ÷ $b = $q（颗）。"
                )
            }
            else -> {
                val m = rng.nextInt(2, 9)
                val cm = rng.nextInt(15, 85)
                val ans = m * 100 + cm
                val (opts, cIdx) = buildIntOptions(ans, rng)
                buildMathQuestion(
                    id = "DYN_M2_${idx}_$ts",
                    grade = 2,
                    title = "二年级 · 长度单位换算",
                    source = "动态无限练 · 米与厘米",
                    questionText = "${m}米${cm}厘米 = （ ？ ）厘米",
                    options = opts,
                    correctIdx = cIdx,
                    hint1 = "1 米 = 100 厘米。",
                    hint2 = "${m}米就是 ${m * 100} 厘米，再加上 ${cm} 厘米。",
                    hint3 = "${m * 100} + $cm = $ans 厘米。"
                )
            }
        }
    }

    private fun generateGrade3Math(idx: Int, ts: Long, rng: Random): Question {
        return when (idx % 3) {
            0 -> {
                val l = rng.nextInt(8, 22)
                val w = rng.nextInt(4, l)
                val ans = (l + w) * 2
                val (opts, cIdx) = buildIntOptions(ans, rng)
                buildMathQuestion(
                    id = "DYN_M3_${idx}_$ts",
                    grade = 3,
                    title = "三年级 · 长方形周长",
                    source = "动态无限练 · 图形周长",
                    questionText = "一个长方形花坛长 ${l} 米、宽 ${w} 米，它的周长是多少米？",
                    options = opts,
                    correctIdx = cIdx,
                    hint1 = "长方形周长公式：(长 + 宽) × 2。",
                    hint2 = "长 + 宽 = ${l + w}，再乘 2 即可。",
                    hint3 = "($l + $w) × 2 = $ans（米）。"
                )
            }
            1 -> {
                val a = rng.nextInt(14, 46)
                val b = rng.nextInt(3, 9)
                val ans = a * b
                val (opts, cIdx) = buildIntOptions(ans, rng)
                buildMathQuestion(
                    id = "DYN_M3_${idx}_$ts",
                    grade = 3,
                    title = "三年级 · 两位数乘一位数",
                    source = "动态无限练 · 笔算乘法",
                    questionText = "计算算式：$a × $b = ？",
                    options = opts,
                    correctIdx = cIdx,
                    hint1 = "把 $a 拆成 ${(a / 10) * 10} + ${a % 10} 分别乘 $b 再相加。",
                    hint2 = "${(a / 10) * 10} × $b = ${(a / 10) * 10 * b}，加上 ${a % 10} × $b。",
                    hint3 = "$a × $b = $ans。"
                )
            }
            else -> {
                val kg = rng.nextInt(2, 8)
                val gExtra = rng.nextInt(1, 9) * 100
                val ans = kg * 1000 + gExtra
                val (opts, cIdx) = buildIntOptions(ans, rng, spread = 500)
                buildMathQuestion(
                    id = "DYN_M3_${idx}_$ts",
                    grade = 3,
                    title = "三年级 · 千克与克",
                    source = "动态无限练 · 质量单位",
                    questionText = "${kg}千克${gExtra}克 一共是多少克？",
                    options = opts,
                    correctIdx = cIdx,
                    hint1 = "1 千克 = 1000 克。",
                    hint2 = "${kg}千克是 ${kg * 1000} 克。",
                    hint3 = "${kg * 1000} + $gExtra = $ans 克。"
                )
            }
        }
    }

    private fun generateGrade4Math(idx: Int, ts: Long, rng: Random): Question {
        return when (idx % 3) {
            0 -> {
                val k = rng.nextInt(3, 18)
                val ans = k * 100
                val (opts, cIdx) = buildIntOptions(ans, rng, spread = 100)
                buildMathQuestion(
                    id = "DYN_M4_${idx}_$ts",
                    grade = 4,
                    title = "四年级 · 简便运算",
                    source = "动态无限练 · 乘法结合律",
                    questionText = "巧算：25 × $k × 4 = ？",
                    options = opts,
                    correctIdx = cIdx,
                    hint1 = "利用乘法交换律与结合律，优先算 25 × 4 = 100。",
                    hint2 = "原式变成 100 × $k。",
                    hint3 = "25 × 4 × $k = 100 × $k = $ans。"
                )
            }
            1 -> {
                val l = rng.nextInt(12, 26)
                val w = rng.nextInt(5, 11)
                val ans = l * w
                val (opts, cIdx) = buildIntOptions(ans, rng)
                buildMathQuestion(
                    id = "DYN_M4_${idx}_$ts",
                    grade = 4,
                    title = "四年级 · 面积与倍数",
                    source = "动态无限练 · 几何计算",
                    questionText = "一块长方形菜地长 ${l} 米，宽 ${w} 米，它的面积是多少平方米？",
                    options = opts,
                    correctIdx = cIdx,
                    hint1 = "长方形面积 = 长 × 宽。",
                    hint2 = "估算一下：大约在 ${(l / 10 * 10) * w} 以上，个位数字是 ${ans % 10}。",
                    hint3 = "$l × $w = $ans（平方米）。"
                )
            }
            else -> {
                val speed = rng.nextInt(45, 85)
                val hours = rng.nextInt(3, 8)
                val ans = speed * hours
                val (opts, cIdx) = buildIntOptions(ans, rng)
                buildMathQuestion(
                    id = "DYN_M4_${idx}_$ts",
                    grade = 4,
                    title = "四年级 · 行程问题",
                    source = "动态无限练 · 路程=速度×时间",
                    questionText = "一辆汽车每小时行驶 $speed 千米，连续行驶 $hours 小时一共走多少千米？",
                    options = opts,
                    correctIdx = cIdx,
                    hint1 = "行程问题基本数量关系：路程 = 速度 × 时间。",
                    hint2 = "个位 ${speed % 10} × $hours 的尾数是 ${ans % 10}。",
                    hint3 = "$speed × $hours = $ans（千米）。"
                )
            }
        }
    }

    private fun generateGrade5Math(idx: Int, ts: Long, rng: Random): Question {
        return when (idx % 3) {
            0 -> {
                val a = rng.nextInt(2, 9)
                val x = rng.nextInt(4, 21)
                val b = rng.nextInt(3, 18)
                val rhs = a * x + b
                val (opts, cIdx) = buildIntOptions(x, rng)
                buildMathQuestion(
                    id = "DYN_M5_${idx}_$ts",
                    grade = 5,
                    title = "五年级 · 解简易方程",
                    source = "动态无限练 · 简易方程",
                    questionText = "解方程：${a}x + $b = $rhs，x 的值是多少？",
                    options = opts,
                    correctIdx = cIdx,
                    hint1 = "先把 ${a}x 看作一个整体，两边同时减去 $b。",
                    hint2 = "${a}x = ${rhs - b}，再除以 $a。",
                    hint3 = "${a}x = ${rhs - b}，x = ${rhs - b} ÷ $a = $x。"
                )
            }
            1 -> {
                val base = rng.nextInt(6, 18) * 2
                val height = rng.nextInt(5, 16)
                val ans = base * height / 2
                val (opts, cIdx) = buildIntOptions(ans, rng)
                buildMathQuestion(
                    id = "DYN_M5_${idx}_$ts",
                    grade = 5,
                    title = "五年级 · 三角形面积",
                    source = "动态无限练 · 多边形面积",
                    questionText = "一个三角形底边长 $base 厘米，对应的高为 $height 厘米，面积是多少平方厘米？",
                    options = opts,
                    correctIdx = cIdx,
                    hint1 = "三角形面积 = 底 × 高 ÷ 2（千万别忘记除以 2）。",
                    hint2 = "可以先算 ${base / 2} × $height。",
                    hint3 = "$base × $height ÷ 2 = $ans（平方厘米）。"
                )
            }
            else -> {
                val unitTenths = rng.nextInt(12, 45)
                val count = rng.nextInt(2, 6) * 5
                val ans = unitTenths * count / 10
                val unitStr = "${unitTenths / 10}.${unitTenths % 10}"
                val (opts, cIdx) = buildIntOptions(ans, rng)
                buildMathQuestion(
                    id = "DYN_M5_${idx}_$ts",
                    grade = 5,
                    title = "五年级 · 小数乘法应用",
                    source = "动态无限练 · 小数运算",
                    questionText = "每支水笔 $unitStr 元，买 $count 支一共需要多少元？",
                    options = opts,
                    correctIdx = cIdx,
                    hint1 = "先按整数算出 $unitTenths × $count，再向左移动 1 位小数点。",
                    hint2 = "总价是整数，个位数字是 ${ans % 10}。",
                    hint3 = "$unitStr × $count = $ans（元）。"
                )
            }
        }
    }

    private fun generateGrade6Math(idx: Int, ts: Long, rng: Random): Question {
        return when (idx % 3) {
            0 -> {
                val pct = listOf(15, 20, 25, 40, 75, 80).random(rng)
                val total = listOf(40, 80, 120, 200, 300).random(rng)
                val ans = total * pct / 100
                val (opts, cIdx) = buildIntOptions(ans, rng)
                buildMathQuestion(
                    id = "DYN_M6_${idx}_$ts",
                    grade = 6,
                    title = "六年级 · 百分数应用",
                    source = "动态无限练 · 百分数",
                    questionText = "某书店原价 $total 元的百科全书打 ${pct / 10.0} 折（即原价的 $pct%），现价是多少元？",
                    options = opts,
                    correctIdx = cIdx,
                    hint1 = "求一个数的百分之几是多少，用乘法：$total × $pct%。",
                    hint2 = "每 100 元对应 $pct 元。",
                    hint3 = "$total × $pct ÷ 100 = $ans（元）。"
                )
            }
            1 -> {
                val ratioA = rng.nextInt(2, 6)
                val ratioB = rng.nextInt(3, 8)
                val k = rng.nextInt(4, 15)
                val total = (ratioA + ratioB) * k
                val ans = ratioA * k
                val (opts, cIdx) = buildIntOptions(ans, rng)
                buildMathQuestion(
                    id = "DYN_M6_${idx}_$ts",
                    grade = 6,
                    title = "六年级 · 按比例分配",
                    source = "动态无限练 · 比的应用",
                    questionText = "六年级共有 $total 本图书，按 $ratioA : $ratioB 分给一班和二班，一班分到多少本？",
                    options = opts,
                    correctIdx = cIdx,
                    hint1 = "总份数为 $ratioA + $ratioB = ${ratioA + ratioB} 份。",
                    hint2 = "每份数量为 $total ÷ ${ratioA + ratioB} = $k 本。",
                    hint3 = "一班分到 $k × $ratioA = $ans（本）。"
                )
            }
            else -> {
                val denom = listOf(3, 4, 5, 6, 8).random(rng)
                val numer = rng.nextInt(2, denom)
                val k = rng.nextInt(4, 14)
                val total = denom * k
                val ans = total - numer * k
                val (opts, cIdx) = buildIntOptions(ans, rng)
                buildMathQuestion(
                    id = "DYN_M6_${idx}_$ts",
                    grade = 6,
                    title = "六年级 · 分数应用题",
                    source = "动态无限练 · 分数乘法",
                    questionText = "一条公路全长 $total 米，已经修了全长的 $numer/$denom，还剩多少米没修？",
                    options = opts,
                    correctIdx = cIdx,
                    hint1 = "先求未修占全长的几分之几：1 - $numer/$denom = ${denom - numer}/$denom。",
                    hint2 = "全长的 1/$denom 是 $k 米。",
                    hint3 = "$total × (1 - $numer/$denom) = $ans（米）。"
                )
            }
        }
    }
}

package com.example.data

import com.example.model.Question
import com.example.model.Subject
import kotlin.random.Random

/**
 * Generates dynamic, parameterized practice questions across Grades 1-6 so kids can drill endlessly without memorizing fixed answers.
 */
object DynamicQuestionEngine {

    fun generateMathQuestion(
        grade: Int,
        index: Int = 0,
        rng: Random = Random
    ): Question {
        val g = grade.coerceIn(1, 6)
        val ts = System.nanoTime()
        return when (g) {
            1 -> generateGrade1Math(index, ts, rng)
            2 -> generateGrade2Math(index, ts, rng)
            3 -> generateGrade3Math(index, ts, rng)
            4 -> generateGrade4Math(index, ts, rng)
            5 -> generateGrade5Math(index, ts, rng)
            else -> generateGrade6Math(index, ts, rng)
        }
    }

    fun generateUnlimitedPracticeSet(
        grade: Int,
        subject: Subject,
        count: Int = 5,
        rng: Random = Random
    ): List<Question> {
        val g = grade.coerceIn(1, 6)
        if (subject == Subject.MATH) {
            return (0 until count).map { idx -> generateMathQuestion(g, idx, rng) }
        }
        val exactPool = QuestionRepository.getAllQuestions()
            .filter { it.grade == g && it.subject == subject && !it.isMultipleChoice }
        val fallbackPool = QuestionRepository.getAllQuestions()
            .filter { it.subject == subject && !it.isMultipleChoice }
        val combined = (exactPool.shuffled(rng) + fallbackPool.shuffled(rng)).distinctBy { it.id }
        return combined.take(count).mapIndexed { idx, q ->
            q.copy(id = "DYN_${subject.name}_G${g}_${idx}_${rng.nextInt(10000)}")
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

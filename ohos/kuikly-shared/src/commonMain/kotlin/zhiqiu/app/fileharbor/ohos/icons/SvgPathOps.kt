package zhiqiu.app.fileharbor.ohos.icons

/** 与渲染后端无关的 SVG path 绘制指令，供 Compose 与 Kuikly DSL 两套 Canvas 复用。 */
sealed class PathOp {
    data class MoveTo(val x: Float, val y: Float) : PathOp()
    data class LineTo(val x: Float, val y: Float) : PathOp()
    data class QuadTo(val x1: Float, val y1: Float, val x2: Float, val y2: Float) : PathOp()
    data class CubicTo(
        val x1: Float, val y1: Float, val x2: Float, val y2: Float, val x3: Float, val y3: Float,
    ) : PathOp()
    object Close : PathOp()
}

private val TOKEN = Regex("[MmLlHhVvCcSsQqTtAaZz]|[-+]?(?:\\d*\\.\\d+|\\d+\\.?)(?:[eE][-+]?\\d+)?")

/** 解析 SVG path（M/L/H/V/C/S/Q/T/A/Z，绝对+相对），按 scale 缩放；椭圆弧采样为 LineTo 序列。 */
fun parseSvgPath(d: String, scale: Float): List<PathOp> {
    val tokens = TOKEN.findAll(d).map { it.value }.toList()
    val ops = mutableListOf<PathOp>()
    var i = 0
    var cmd = ' '
    var cx = 0f
    var cy = 0f
    var sx = 0f
    var sy = 0f
    var lastCtrlX = 0f
    var lastCtrlY = 0f
    var lastCmd = ' '

    fun num(): Float = tokens[i++].toFloat() * scale
    fun isNum(): Boolean = i < tokens.size && tokens[i][0] !in "MmLlHhVvCcSsQqTtAaZz"

    fun arcOps(cnx: Float, cny: Float, rx: Float, ry: Float, rotDeg: Float, large: Boolean, sweep: Boolean, ex: Float, ey: Float) {
        val rad = rotDeg.toDouble() * kotlin.math.PI / 180.0
        val cosR = kotlin.math.cos(rad)
        val sinR = kotlin.math.sin(rad)
        val dx2 = (cnx - ex) / 2.0
        val dy2 = (cny - ey) / 2.0
        val x1p = cosR * dx2 + sinR * dy2
        val y1p = -sinR * dx2 + cosR * dy2
        var rxa = kotlin.math.abs(rx).toDouble()
        var rya = kotlin.math.abs(ry).toDouble()
        if (rxa < 1e-6 || rya < 1e-6) {
            ops.add(PathOp.LineTo(ex, ey))
            return
        }
        val lam = (x1p * x1p) / (rxa * rxa) + (y1p * y1p) / (rya * rya)
        if (lam > 1.0) {
            val s = kotlin.math.sqrt(lam)
            rxa *= s
            rya *= s
        }
        val num = rxa * rxa * rya * rya - rxa * rxa * y1p * y1p - rya * rya * x1p * x1p
        val den = rxa * rxa * y1p * y1p + rya * rya * x1p * x1p
        val coef = if (large == sweep) -kotlin.math.sqrt(maxOf(0.0, num / den)) else kotlin.math.sqrt(maxOf(0.0, num / den))
        val cxp = coef * (rxa * y1p / rya)
        val cyp = coef * (-rya * x1p / rxa)
        val ccx = cosR * cxp - sinR * cyp + (cnx + ex) / 2.0
        val ccy = sinR * cxp + cosR * cyp + (cny + ey) / 2.0
        var theta = kotlin.math.atan2((y1p - cyp) / rya, (x1p - cxp) / rxa)
        var delta = kotlin.math.atan2((-y1p - cyp) / rya, (-x1p - cxp) / rxa) - theta
        if (sweep && delta < 0) delta += 2 * kotlin.math.PI
        if (!sweep && delta > 0) delta -= 2 * kotlin.math.PI
        val steps = maxOf(2, kotlin.math.ceil(kotlin.math.abs(delta) / (kotlin.math.PI / 18)).toInt())
        for (k in 1..steps) {
            val a = theta + delta * k / steps
            val px = ccx + cosR * rxa * kotlin.math.cos(a) - sinR * rya * kotlin.math.sin(a)
            val py = ccy + sinR * rxa * kotlin.math.cos(a) + cosR * rya * kotlin.math.sin(a)
            ops.add(PathOp.LineTo(px.toFloat(), py.toFloat()))
        }
    }

    while (i < tokens.size) {
        if (!isNum()) {
            cmd = tokens[i++][0]
        }
        when (cmd.uppercaseChar()) {
            'M' -> {
                val x = num(); val y = num()
                val abs = cmd == 'M'
                cx = if (abs) x else cx + x
                cy = if (abs) y else cy + y
                ops.add(PathOp.MoveTo(cx, cy))
                sx = cx; sy = cy
                cmd = if (abs) 'l' else 'L'
                lastCmd = 'M'
            }
            'L' -> {
                val x = num(); val y = num()
                val abs = cmd == 'L'
                cx = if (abs) x else cx + x
                cy = if (abs) y else cy + y
                ops.add(PathOp.LineTo(cx, cy))
                lastCtrlX = cx; lastCtrlY = cy; lastCmd = 'L'
            }
            'H' -> {
                val x = num()
                cx = if (cmd == 'H') x else cx + x
                ops.add(PathOp.LineTo(cx, cy))
                lastCtrlX = cx; lastCtrlY = cy; lastCmd = 'H'
            }
            'V' -> {
                val y = num()
                cy = if (cmd == 'V') y else cy + y
                ops.add(PathOp.LineTo(cx, cy))
                lastCtrlX = cx; lastCtrlY = cy; lastCmd = 'V'
            }
            'C' -> {
                val x1 = num(); val y1 = num(); val x2 = num(); val y2 = num(); val x = num(); val y = num()
                val abs = cmd == 'C'
                val ax1 = if (abs) x1 else cx + x1
                val ay1 = if (abs) y1 else cy + y1
                val ax2 = if (abs) x2 else cx + x2
                val ay2 = if (abs) y2 else cy + y2
                val ax = if (abs) x else cx + x
                val ay = if (abs) y else cy + y
                ops.add(PathOp.CubicTo(ax1, ay1, ax2, ay2, ax, ay))
                lastCtrlX = ax2; lastCtrlY = ay2
                cx = ax; cy = ay; lastCmd = 'C'
            }
            'S' -> {
                val x2 = num(); val y2 = num(); val x = num(); val y = num()
                val abs = cmd == 'S'
                val ax1 = if (lastCmd == 'C' || lastCmd == 'S') 2 * cx - lastCtrlX else cx
                val ay1 = if (lastCmd == 'C' || lastCmd == 'S') 2 * cy - lastCtrlY else cy
                val ax2 = if (abs) x2 else cx + x2
                val ay2 = if (abs) y2 else cy + y2
                val ax = if (abs) x else cx + x
                val ay = if (abs) y else cy + y
                ops.add(PathOp.CubicTo(ax1, ay1, ax2, ay2, ax, ay))
                lastCtrlX = ax2; lastCtrlY = ay2
                cx = ax; cy = ay; lastCmd = 'S'
            }
            'Q' -> {
                val x1 = num(); val y1 = num(); val x = num(); val y = num()
                val abs = cmd == 'Q'
                val ax1 = if (abs) x1 else cx + x1
                val ay1 = if (abs) y1 else cy + y1
                val ax = if (abs) x else cx + x
                val ay = if (abs) y else cy + y
                ops.add(PathOp.QuadTo(ax1, ay1, ax, ay))
                lastCtrlX = ax1; lastCtrlY = ay1
                cx = ax; cy = ay; lastCmd = 'Q'
            }
            'T' -> {
                val x = num(); val y = num()
                val abs = cmd == 'T'
                val ax1 = if (lastCmd == 'Q' || lastCmd == 'T') 2 * cx - lastCtrlX else cx
                val ay1 = if (lastCmd == 'Q' || lastCmd == 'T') 2 * cy - lastCtrlY else cy
                val ax = if (abs) x else cx + x
                val ay = if (abs) y else cy + y
                ops.add(PathOp.QuadTo(ax1, ay1, ax, ay))
                lastCtrlX = ax1; lastCtrlY = ay1
                cx = ax; cy = ay; lastCmd = 'T'
            }
            'A' -> {
                val rx = num(); val ry = num(); val rot = num()
                val large = num() != 0f; val sweep = num() != 0f
                val x = num(); val y = num()
                val abs = cmd == 'A'
                val ax = if (abs) x else cx + x
                val ay = if (abs) y else cy + y
                arcOps(cx, cy, rx, ry, rot, large, sweep, ax, ay)
                cx = ax; cy = ay; lastCmd = 'A'
            }
            'Z' -> {
                ops.add(PathOp.Close)
                cx = sx; cy = sy; lastCmd = 'Z'
                cmd = ' '
            }
            else -> i++
        }
    }
    return ops
}

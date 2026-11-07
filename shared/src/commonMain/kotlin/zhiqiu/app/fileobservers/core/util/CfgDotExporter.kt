package zhiqiu.app.fileobservers.core.util

/**
 * 将方法级 CFG（[IrMethodData]）导出为 Graphviz DOT。
 * 样式与应用内 CFG 画布对齐，可直接交给 `dot` / Graphviz Online 渲染。
 */
object CfgDotExporter {

    fun toDot(method: IrMethodData): String {
        val graphId = sanitizeId(method.methodName.ifBlank { "cfg" })
        val sb = StringBuilder()
        sb.append("digraph \"").append(escape(graphId)).append("\" {\n")
        sb.append("  graph [")
            .append("rankdir=TB, ")
            .append("bgcolor=\"#F5F7FA\", ")
            .append("pad=\"0.4\", ")
            .append("nodesep=\"0.55\", ")
            .append("ranksep=\"0.7\", ")
            .append("label=\"").append(escape(method.methodSignature)).append("\", ")
            .append("labelloc=t, ")
            .append("fontname=\"Helvetica\", ")
            .append("fontsize=12")
            .append("];\n")
        sb.append("  node [")
            .append("shape=box, ")
            .append("style=\"rounded,filled\", ")
            .append("fillcolor=\"#FAFBFC\", ")
            .append("color=\"#CFD8DC\", ")
            .append("fontname=\"Helvetica\", ")
            .append("fontsize=10, ")
            .append("margin=\"0.18,0.12\"")
            .append("];\n")
        sb.append("  edge [fontsize=9, fontname=\"Helvetica\", arrowsize=0.7];\n")

        for (block in method.basicBlocks) {
            sb.append("  BB").append(block.id)
                .append(" [label=\"").append(escape(blockLabel(block))).append("\"];\n")
        }

        for (edge in method.edges) {
            val style = edgeStyle(edge.type)
            sb.append("  BB").append(edge.from)
                .append(" -> BB").append(edge.to)
                .append(" [label=\"").append(escape(style.label)).append("\"")
                .append(", color=\"").append(style.color).append('"')
            if (style.style != null) sb.append(", style=\"").append(style.style).append('"')
            if (style.fontColor != null) sb.append(", fontcolor=\"").append(style.fontColor).append('"')
            sb.append("];\n")
        }

        sb.append("}\n")
        return sb.toString()
    }

    fun suggestedFileName(method: IrMethodData): String {
        val base = sanitizeId(method.methodName.ifBlank { "method" })
        return "cfg_$base.dot"
    }

    private fun blockLabel(block: BasicBlock): String {
        val header = "BB${block.id}  ·  0x${block.startOffset.toString(16)}"
        if (block.instructions.isEmpty()) return header
        val lines = block.instructions.map { inst ->
            buildString {
                append(inst.opcode)
                if (inst.registers.isNotBlank()) append(' ').append(inst.registers)
                if (inst.extra.isNotBlank()) append(' ').append(inst.extra)
            }
        }
        // 真实换行交给 escape() 转成 DOT 的 \n
        return (listOf(header) + lines).joinToString("\n")
    }

    private data class EdgeStyle(
        val label: String,
        val color: String,
        val style: String? = null,
        val fontColor: String? = null
    )

    private fun edgeStyle(type: EdgeType): EdgeStyle = when (type) {
        EdgeType.FALL_THROUGH -> EdgeStyle("fall", color = "#90A4AE", fontColor = "#607D8B")
        EdgeType.CONDITIONAL_TRUE -> EdgeStyle("true", color = "#2E7D32", fontColor = "#2E7D32")
        EdgeType.CONDITIONAL_FALSE -> EdgeStyle("false", color = "#C62828", fontColor = "#C62828")
        EdgeType.UNCONDITIONAL -> EdgeStyle("goto", color = "#607D8B", fontColor = "#607D8B")
        EdgeType.SWITCH -> EdgeStyle("switch", color = "#6A1B9A", fontColor = "#6A1B9A")
        EdgeType.EXCEPTION -> EdgeStyle("exc", color = "#EF6C00", style = "dashed", fontColor = "#EF6C00")
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.map { c ->
            if (c.isLetterOrDigit() || c == '_' || c == '$') c else '_'
        }.joinToString("")
        return cleaned.ifBlank { "cfg" }
    }

    private fun escape(text: String): String = buildString(text.length) {
        for (c in text) {
            when (c) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(c)
            }
        }
    }
}

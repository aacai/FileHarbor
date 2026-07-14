package zhiqiu.app.fileobservers.ui.screen.nativeeditor

/**
 * 非通用（基于正则规则无法优雅表达）语言的语法高亮器集合：Ini / Smali / Log。
 * 它们都实现 [SyntaxHighlighter]，与 [RegexSyntaxHighlighter] 可互换使用。
 */

/** Ini 文件高亮：分节 [section]、key = value、行内/整行注释 ; 与 #。 */
internal class IniSyntaxHighlighter : SyntaxHighlighter {
    override fun tokenize(
        line: String,
        prevState: HighlightState?,
    ): Pair<List<Token>, HighlightState> {
        val tokens = mutableListOf<Token>()
        var pos = 0
        var i = 0
        while (i < line.length && line[i].isWhitespace()) i++
        // 整行/行内注释
        if (i < line.length && (line[i] == ';' || line[i] == '#')) {
            tokens.add(Token(i, line.length, TokenType.Comment))
            return Pair(tokens, HighlightState())
        }
        // 分节头 [name]
        if (i < line.length && line[i] == '[') {
            val close = line.indexOf(']', i)
            if (close > i) {
                tokens.add(Token(i, close + 1, TokenType.Type))
                pos = close + 1
            }
        } else {
            // key = value / key : value
            val sep = line.indexOfFirst { it == '=' || it == ':' }
            if (sep > i) {
                tokens.add(Token(i, sep, TokenType.Keyword))
                tokens.add(Token(sep, sep + 1, TokenType.Operator))
                pos = sep + 1
                while (pos < line.length && line[pos].isWhitespace()) pos++
            }
        }
        // 值部分：引号字符串 / 数字 / 其余
        if (pos < line.length) {
            val rest = line.substring(pos)
            if (rest.startsWith("\"") || rest.startsWith("'")) {
                var q = pos + 1
                while (q < line.length) {
                    if (line[q] == '\\' && q + 1 < line.length) {
                        q += 2
                    } else if (line[q] == line[pos]) {
                        q++
                        break
                    } else {
                        q++
                    }
                }
                tokens.add(Token(pos, q, TokenType.String))
                pos = q
            }
            // 行尾注释
            val ci = line.indexOfFirst { it == ';' || it == '#' }
            if (ci > pos) {
                val num = Regex("\\d+(?:\\.\\d+)?").find(line, pos)
                if (num != null && num.range.first == pos) {
                    tokens.add(Token(num.range.first, num.range.last + 1, TokenType.Number))
                    pos = num.range.last + 1
                }
                if (pos < ci) tokens.add(Token(pos, ci, TokenType.Plain))
                tokens.add(Token(ci, line.length, TokenType.Comment))
                pos = line.length
            } else if (pos < line.length) {
                val num = Regex("-?\\d+(?:\\.\\d+)?").find(line, pos)
                if (num != null && num.range.first == pos && num.range.last + 1 >= line.length) {
                    tokens.add(Token(num.range.first, num.range.last + 1, TokenType.Number))
                    pos = num.range.last + 1
                }
                if (pos < line.length) tokens.add(Token(pos, line.length, TokenType.Plain))
            }
        }
        return Pair(tokens, HighlightState())
    }
}

/**
 * Smali（Dalvik 字节码）高亮：
 * - 指令（含 - 的助记符，如 invoke-virtual / const-string）→ Function
 * - .directive 指令（.class/.method/.field 等）→ Keyword
 * - 类型 Lpkg/Name; 与原生类型字符 → Type
 * - 寄存器 v0/p0 → Number
 * - 字符串 "..." → String，# 注释 → Comment
 */
internal class SmaliSyntaxHighlighter : SyntaxHighlighter {
    private val primitiveTypes = setOf('Z', 'B', 'S', 'C', 'I', 'J', 'F', 'D', 'V')

    override fun tokenize(
        line: String,
        prevState: HighlightState?,
    ): Pair<List<Token>, HighlightState> {
        val tokens = mutableListOf<Token>()
        var pos = 0
        // 整行注释
        var sp = 0
        while (sp < line.length && line[sp].isWhitespace()) sp++
        if (sp < line.length && line[sp] == '#') {
            tokens.add(Token(sp, line.length, TokenType.Comment))
            return Pair(tokens, HighlightState())
        }

        while (pos < line.length) {
            val c = line[pos]
            when {
                c.isWhitespace() -> {
                    var end = pos
                    while (end < line.length && line[end].isWhitespace()) end++
                    tokens.add(Token(pos, end, TokenType.Plain))
                    pos = end
                }

                c == '#' -> {
                    tokens.add(Token(pos, line.length, TokenType.Comment))
                    pos = line.length
                }

                c == '"' -> {
                    var end = pos + 1
                    while (end < line.length) {
                        if (line[end] == '\\' && end + 1 < line.length) {
                            end += 2
                        } else if (line[end] == '"') {
                            end++
                            break
                        } else {
                            end++
                        }
                    }
                    tokens.add(Token(pos, end, TokenType.String))
                    pos = end
                }

                c == '.' -> {
                    // .directive（取 . 到空白/注释前）
                    var end = pos + 1
                    while (end < line.length &&
                        line[end] != ' ' &&
                        line[end] != '#' &&
                        line[end] != '\t'
                    ) {
                        end++
                    }
                    tokens.add(Token(pos, end, TokenType.Keyword))
                    pos = end
                }

                c.isLetter() -> {
                    var end = pos
                    while (end < line.length &&
                        (
                            line[end].isLetterOrDigit() ||
                                line[end] == '-' ||
                                line[end] == '_' ||
                                line[end] == '/'
                        )
                    ) {
                        end++
                    }
                    val word = line.substring(pos, end)
                    val type =
                        if ('-' in word) {
                            TokenType.Function // invoke-virtual / const-string 等指令
                        } else if (word == "true" || word == "false" || word == "null") {
                            TokenType.Keyword
                        } else {
                            TokenType.Plain
                        }
                    tokens.add(Token(pos, end, type))
                    pos = end
                }

                c == 'L' -> {
                    // Lpackage/Name; 类型引用
                    val close = line.indexOf(';', pos)
                    if (close > pos) {
                        tokens.add(Token(pos, close + 1, TokenType.Type))
                        pos = close + 1
                    } else {
                        tokens.add(Token(pos, pos + 1, TokenType.Plain))
                        pos++
                    }
                }

                c in primitiveTypes &&
                    (
                        pos + 1 >= line.length ||
                            line[pos + 1] == ' ' ||
                            line[pos + 1] == ';' ||
                            line[pos + 1] == ',' ||
                            line[pos + 1] == '\t'
                    ) -> {
                    tokens.add(Token(pos, pos + 1, TokenType.Type))
                    pos++
                }

                (c == 'v' || c == 'p') &&
                    pos + 1 < line.length &&
                    line[pos + 1].isDigit() -> {
                    var end = pos + 1
                    while (end < line.length && line[end].isDigit()) end++
                    tokens.add(Token(pos, end, TokenType.Number)) // 寄存器
                    pos = end
                }

                c.isDigit() || (c == '-' && pos + 1 < line.length && line[pos + 1].isDigit()) -> {
                    var end = pos
                    if (c == '-') end++
                    while (end < line.length &&
                        (
                            line[end].isDigit() ||
                                line[end] == 'x' ||
                                line[end] == 'X' ||
                                line[end] == '.' ||
                                line[end] == '-'
                        )
                    ) {
                        end++
                    }
                    tokens.add(Token(pos, end, TokenType.Number))
                    pos = end
                }

                else -> {
                    tokens.add(Token(pos, pos + 1, TokenType.Plain))
                    pos++
                }
            }
        }
        return Pair(tokens, HighlightState())
    }
}

/**
 * 日志（logcat 风格）高亮：
 * - 前导时间戳（YYYY-MM-DD HH:MM:SS.mmm 或 MM-DD HH:MM:SS.mmm）→ Number
 * - 级别字母 V/D/I/W/E/F/A → Keyword
 * - 级别后的 Tag（LEVEL/Tag）→ Type
 * - 消息分隔符 : → Operator，消息正文 → Plain
 */
internal class LogSyntaxHighlighter : SyntaxHighlighter {
    private val levelRegex = Regex("[VDIWEFA](?:/[\\w./-]+)?")
    private val tsRegex = Regex("\\d{2,4}[-/]\\d{2}[-/]\\d{2}[ T]\\d{2}:\\d{2}:\\d{2}(?:\\.\\d+)?")

    override fun tokenize(
        line: String,
        prevState: HighlightState?,
    ): Pair<List<Token>, HighlightState> {
        val tokens = mutableListOf<Token>()
        var pos = 0

        val ts = tsRegex.find(line, pos)
        if (ts != null && ts.range.first == 0) {
            tokens.add(Token(ts.range.first, ts.range.last + 1, TokenType.Number))
            pos = ts.range.last + 1
        }
        while (pos < line.length && line[pos].isWhitespace()) pos++

        val lv = levelRegex.find(line, pos)
        if (lv != null && lv.range.first == pos) {
            tokens.add(Token(lv.range.first, lv.range.first + 1, TokenType.Keyword))
            val slash = lv.value.indexOf('/')
            if (slash > 0) {
                tokens.add(
                    Token(
                        lv.range.first + slash + 1,
                        lv.range.last + 1,
                        TokenType.Type,
                    ),
                )
            }
            pos = lv.range.last + 1
        }

        while (pos < line.length && line[pos].isWhitespace()) pos++

        val colon = line.indexOf(':', pos)
        if (colon >= pos) {
            if (colon > pos) tokens.add(Token(pos, colon, TokenType.Plain))
            tokens.add(Token(colon, colon + 1, TokenType.Operator))
            if (colon + 1 < line.length) {
                tokens.add(Token(colon + 1, line.length, TokenType.Plain))
            }
        } else if (pos < line.length) {
            tokens.add(Token(pos, line.length, TokenType.Plain))
        }

        return Pair(tokens, HighlightState())
    }
}

/** 根据语言创建对应的语法高亮器：Ini/Smali/Log 使用专用实现，其余走通用正则高亮器。 */
internal fun createSyntaxHighlighter(language: EditorLanguage): SyntaxHighlighter =
    when (language) {
        EditorLanguage.Ini -> IniSyntaxHighlighter()
        EditorLanguage.Smali -> SmaliSyntaxHighlighter()
        EditorLanguage.Log -> LogSyntaxHighlighter()
        else -> RegexSyntaxHighlighter(HighlightRules.forLanguage(language))
    }

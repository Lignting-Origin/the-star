package org.lignting.thestar.styles.compile

/**
 * 一条已折叠的 CSS 声明。
 *
 * @property property CSS 属性名（kebab-case）
 * @property value CSS 值文本
 * @author lignting
 * @since 0.0.1
 */
internal data class StyleDeclaration(
    val property: String,
    val value: String,
) {

    /** 序列化成 `property:value`，用于哈希与产物。 */
    val text: String
        get() = "$property:$value"
}

/**
 * 把 Kotlin 属性名转成 CSS 属性名。
 *
 * 关键设计点：只处理 camelCase → kebab-case；首批属性里没有连续大写，
 * 遇到时按单个大写字母逐个转换，结果仍可读。
 *
 * @return CSS 属性名
 */
internal fun String.toCssPropertyName(): String = buildString {
    // 这里不能直接写 forEachIndexed：buildString 的 receiver 是 StringBuilder，
    // 会把「遍历自己」当成遍历，结果永远为空。必须显式指向扩展接收者。
    this@toCssPropertyName.forEachIndexed { index, char ->
        if (char.isUpperCase()) {
            if (index > 0) append('-')
            append(char.lowercaseChar())
        } else {
            append(char)
        }
    }
}

/**
 * 由声明集合算出稳定类名。
 *
 * 关键设计点：
 * - 用 FNV-1a 32 位哈希，跨平台稳定，不依赖 Kotlin 的 `hashCode`
 * - 哈希输入是「属性:值」按声明顺序拼接的文本，顺序不同即不同类
 * - 前缀 `c-` 保证类名以字母开头，符合 CSS 标识符规则
 *
 * @param declarations 按源码顺序排列的声明
 * @return 形如 `c-1a2b3c4d` 的类名
 */
internal fun classNameFor(declarations: List<StyleDeclaration>): String {
    val payload = declarations.joinToString(";") { it.text }
    var hash = -2128831035 // FNV offset basis 0x811c9dc5
    payload.forEach { char ->
        hash = hash xor char.code
        hash *= 16777619
    }
    return "c-" + hash.toUInt().toString(16).padStart(8, '0')
}

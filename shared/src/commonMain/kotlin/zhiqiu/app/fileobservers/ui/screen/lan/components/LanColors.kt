package zhiqiu.app.fileobservers.ui.screen.lan.components

import androidx.compose.ui.graphics.Color

/** 主品牌色（精炼蓝）：统一此前 QQ 蓝与微信绿混用的两套品牌语言。 */
val LanPrimary = Color(0xFF2F6BFF)
val LanPrimaryDark = Color(0xFF1F4FD6)

/** 在线语义色（绿），仅用于「在线」状态点 / 文案，不作为主操作按钮色。 */
val LanOnline = Color(0xFF22C55E)

/** 向后兼容别名：旧组件仍引用 PairBlue / PairBlueDark / PairOnline。 */
val PairBlue = LanPrimary
val PairBlueDark = LanPrimaryDark
val PairOnline = LanOnline

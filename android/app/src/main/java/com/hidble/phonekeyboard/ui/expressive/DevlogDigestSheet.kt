package com.hidble.phonekeyboard.ui.expressive

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** 按日期归档的精简开发摘要条目 */
data class DevlogDayDigest(
    val date: String,
    val headline: String,
    val highlights: List<String>
)

/**
 * Airkey 按日期开发摘要（精选自 docs/DEVLOG.md，按日期倒序展示，纯离线零依赖）。
 */
object AirkeyDevlogDigests {
    val entries: List<DevlogDayDigest> = listOf(
        DevlogDayDigest(
            date = "2026-12-22",
            headline = "纯键盘全链路 V3 物理满速突破（GBK 3.2×、离线部署 6–8×、钩子 V3 千字 0.7 秒）",
            highlights = listOf(
                "Windows GBK 免脚本默认拉满至 10 档 + 滚键默认开启（老用户默认配置自动无损迁移），重标定 1000Hz 卡帧节奏并新增 NumLock 确认态下 0–9 小键盘直出快通道与分级防快捷键清空窗，纯中文提速至 ~92 字/秒、临床混排 120+ 字/秒（3.2×–3.5×）。",
                "离线自动部署重构为 Deflate9 + 零 Shift 纯小写 Base32（免疫 CapsLock），空白 cmd / 空白终端分段调速（头 8 档稳发 + 主体 10 档 1ms 滚键 + 450B 2-in-flight 零空等），耗时由约 1–2 分钟压至 7–17 秒（6×–8×）并保留 SHA-256 强校验。",
                "通用翻译钩子升级 V3：原 32 个无修饰键重组为 2-Key 16×16 零序双键和弦（1 份 USB 报告直传 1 字节，100% 顺序无关）叠加端到端 Raw Deflate 透明压缩（HOOKB 指令与 64 KiB 防 Zip Bomb），纯单向固件千字病程压进 ~0.7 秒，手机蓝牙直连同步提速 15×+。"
            )
        ),
        DevlogDayDigest(
            date = "2026-12-21",
            headline = "双向剪贴板 V2 十二倍扩容（384 KiB）、MTU 517 提速与全栈加固",
            highlights = listOf(
                "双向剪贴板升级 V2（v4.12.0）：ESP32-S3 PSRAM 物理缓冲升至 128 KiB（无 PSRAM 自动回退 32 KiB），PC 与手机端自动 Raw Deflate 透明压缩，同步上限由 32 KiB（~1 万字）提升至 384 KiB（约 13 万纯汉字 / 15–20 万混排）；BLE 协商 MTU=517 叠加压缩提速 5–7 倍。",
                "补齐临床级安全护栏：三端 V1/V2 能力握手并精确提示待升级组件、超限严禁静默降级逐字打字、Win/Mac 传输首尾窗口焦点比对防误贴（切窗仅写剪贴板并提示手动粘贴）、防 Zip Bomb 流式解压、严格 UTF-8 校验、实时收发进度条与 10 万字懒加载渲染。",
                "完成全栈稳定性加固与核心模块化拆解（bridge.c、AiPolishClient、BoardBleProtocol、SAF/剪贴板协调器），极简草稿迁出 SharedPreferences 至独立 AtomicFile，CI 接入 lintLite 与源码同源落盘门禁。"
            )
        ),
        DevlogDayDigest(
            date = "2026-12-18",
            headline = "现病史一般情况与首程查体概括模板补全",
            highlights = listOf(
                "入院「现病史」补齐《病历书写基本规范》发病以来一般情况常规模板，首次病程「病例特点」补齐 2–3 行生命体征与心肺腹查体概括模板，并支持老用户模板与已有患者无损自动升级。",
                "修复入院 AI 拆块对现病史模板的 160 字截断问题，升级单块润色、入院拆块与首程生成默认提示词；编辑器支持一键「填入一般情况 / 填入查体模板」纯净插句。"
            )
        ),
        DevlogDayDigest(
            date = "2026-12-08",
            headline = "全栈深度加固与交互细节打磨",
            highlights = listOf(
                "底部 AI 按键升级为 Material 3 分裂按钮（主执行区 + 下拉切换尾翼），消除文字截断与图标撞车；设置页角落新增按日期开发摘要。",
                "固件、Android 端与 Win/Mac 脚本全面加固：优化急停恢复、低 MTU 分包与长时间运行稳定性，增强手机 AI 接力后台防丢、Windows 剪贴板保护与 macOS 休眠自恢复。"
            )
        ),
        DevlogDayDigest(
            date = "2026-12-07",
            headline = "手机 AI 接力、像素宠物与向导精简",
            highlights = listOf(
                "新增「手机 AI 接力」模式，免 API Key 一键唤起 ChatGPT / Gemini / DeepSeek / 豆包并回填。",
                "上线底部药丸像素陪伴宠物（默认蜡笔小新 + 小橘猫双皮肤），支持专属台词与防遮挡拖拽。",
                "Windows 翻译钩子升级「平滑逐字 / 粘贴加速 (Ctrl+V)」双模式；默认启用极简模式、8 档速度与防中文输入法截胡。",
                "设置页重构为紧凑主屏 + 4 个分类子页，新增仅首次显示的 Win/Mac 电脑适配向导。"
            )
        ),
        DevlogDayDigest(
            date = "2026-12-06",
            headline = "更名 Airkey、翻译钩子与极速纯键盘",
            highlights = listOf(
                "全栈正式更名 Airkey，同步应用与托盘图标；完成纯键盘防误触加固与 9 场景临床 AI 省 Token 改造。",
                "固件落地 USB 1ms 帧同步、多行流水线提速与跨平台「翻译钩子」协议，编码精简为「Win GBK / 钩子翻译」两项。",
                "离线脚本瘦身约 60%，支持 Windows 空白 cmd 与 macOS 空白终端免手敲自动落盘「下载」；macOS 助手支持原生全局 Control+Option+C 热键。"
            )
        ),
        DevlogDayDigest(
            date = "2026-12-04",
            headline = "临床 9 场景 AI 闭环与安全加密",
            highlights = listOf(
                "补齐入院、首程、查房、评估、医患沟通与出院 9 场景 AI 联动及透明规则配置，编辑器顶部可直达对应规则。",
                "评估、沟通与其他文书升级为按日期折叠时间轴与 M3 日历/时钟选择器；接入 Android Keystore 加密存储 API Key。"
            )
        ),
        DevlogDayDigest(
            date = "2026-12-03",
            headline = "临床模板引擎与 AI 润色上线",
            highlights = listOf(
                "落地「科室 → 疾病谱 → 文书分类 → 分块」三层可编辑临床模板库与「上参考 + 下录入」双区编辑器，支持按日期病程管理。",
                "接入 DeepSeek / OpenAI 兼容防幻觉 AI 润色、入院语音自动拆块、首程联动生成与思考强度选择。"
            )
        ),
        DevlogDayDigest(
            date = "2026-12-02",
            headline = "双向剪贴板、Orion 界面与离线部署",
            highlights = listOf(
                "打通 ESP32 双向 Raw HID + BLE 剪贴板回传，Win/Mac 助手精简为单文件并支持通过键盘免联网离线部署。",
                "Android 端重构为 Material 3 Expressive（Orion 风格）多主题界面，新增双链路状态、自由分块与 Obsidian .md 导出、极简模式与内存运行日志。"
            )
        ),
        DevlogDayDigest(
            date = "2026-12-01",
            headline = "项目建仓与双系统键盘基线",
            highlights = listOf(
                "完成 ESP32-S3-Zero 蓝牙 ↔ USB HID 键盘建仓与云端自动编译，支持 Win GBK 中文与 macOS 编码、WS2812 状态灯及物理急停。"
            )
        )
    )
}

/** 设置页角落弹出的轻量按日期开发摘要抽屉 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DevlogDigestSheet(
    appVersionLabel: String,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OrionSheetHeader(
                title = "开发摘要",
                subtitle = "Airkey $appVersionLabel · 共 ${AirkeyDevlogDigests.entries.size} 个开发日记录",
                icon = Icons.Rounded.Article,
                accent = ExpressiveAccents.Ocean
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AirkeyDevlogDigests.entries.forEachIndexed { index, entry ->
                    val isLatest = index == 0
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = if (isLatest) cs.surfaceContainerHigh else cs.surfaceContainer,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isLatest) cs.primary.copy(alpha = 0.28f) else cs.outlineVariant.copy(alpha = 0.22f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isLatest) cs.primaryContainer else cs.surfaceContainerHighest
                                ) {
                                    Text(
                                        text = entry.date,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isLatest) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = entry.headline,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                entry.highlights.forEach { bullet ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 7.dp)
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(if (isLatest) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.55f))
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

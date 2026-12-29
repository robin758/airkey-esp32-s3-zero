package com.hidble.phonekeyboard.ui.expressive

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.ResourceJsonLoader
import com.hidble.phonekeyboard.ResourceJsonLoader.toStringList

/** 按日期归档的精简开发摘要条目 */
data class DevlogDayDigest(
    val date: String,
    val headline: String,
    val highlights: List<String>
)

/** Airkey 按日期开发摘要（从 resources/airkey/devlog_digests.json 离线加载，按日期倒序展示）。 */
object AirkeyDevlogDigests {
    val entries: List<DevlogDayDigest> by lazy {
        val arr = ResourceJsonLoader.loadArrayOrNull("devlog_digests.json") ?: return@lazy emptyList()
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val date = o.optString("date")
                if (date.isBlank()) continue
                val hl = o.optJSONArray("highlights")?.toStringList().orEmpty()
                add(DevlogDayDigest(date = date, headline = o.optString("headline"), highlights = hl))
            }
        }
    }
}

/** 设置页角落弹出的轻量按日期开发摘要抽屉（单层 M3 分段卡片） */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DevlogDigestSheet(
    appVersionLabel: String,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    OrionModalSheet(onDismiss = onDismiss, scrollable = false, spacedBy = 12.dp, bottomPadding = 16.dp) {
        OrionSheetHeader(
            title = "开发摘要",
            subtitle = "Airkey $appVersionLabel · 共 ${AirkeyDevlogDigests.entries.size} 个开发日记录",
            icon = AirkeyIcons.Article,
            accent = cs.primary
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            itemsIndexed(
                items = AirkeyDevlogDigests.entries,
                key = { idx, item -> "${item.date}_$idx" }
            ) { index, entry ->
                val isLatest = index == 0
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = segmentedCardShape(index, AirkeyDevlogDigests.entries.lastIndex, outerCorner = 22.dp, innerCorner = 4.dp),
                    color = cs.surfaceContainerLowest
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            if (isLatest) {
                                Surface(shape = CircleShape, color = cs.primaryContainer) {
                                    Text(
                                        text = entry.date,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = entry.date,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = cs.onSurfaceVariant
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
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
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

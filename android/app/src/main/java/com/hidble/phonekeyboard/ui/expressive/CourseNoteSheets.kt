package com.hidble.phonekeyboard.ui.expressive

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.CourseNoteGroup
import com.hidble.phonekeyboard.PatientNotesStore
import com.hidble.phonekeyboard.PatientRecord
import com.hidble.phonekeyboard.clinical.BlockTemplateNode
import com.hidble.phonekeyboard.clinical.ClinicalTemplateCatalog
import com.hidble.phonekeyboard.clinical.DiseaseNode
import com.hidble.phonekeyboard.clinical.RecordStage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** 解析 yyyy-MM-dd HH:mm 到 Calendar，解析失败自动回退当前时间 */
private fun parseCourseDateTimeToCalendar(raw: String): Calendar {
    val cal = Calendar.getInstance()
    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    val parsed = runCatching { fmt.parse(raw.trim()) }.getOrNull()
    if (parsed != null) cal.time = parsed
    return cal
}

/** 将本地日期转成 Material3 DatePicker 要求的 UTC 午夜毫秒，避免 UTC+8 时区偏移 1 天 */
private fun localDateToUtcMidnightMillis(cal: Calendar): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return utc.timeInMillis
}

/** 点选式病程日期时间选择器（2 槽一体分段条 + 轻量今天/昨天/前天快切） */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CourseDateTimePickerRow(
    dateTimeText: String,
    onDateTimeChange: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val cal = remember(dateTimeText) { parseCourseDateTimeToCalendar(dateTimeText) }
    val fmtDate = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val fmtTime = remember { SimpleDateFormat("HH:mm", Locale.US) }
    val fmtFull = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var useTimeKeyboardInput by remember { mutableStateOf(false) }

    val displayDate = fmtDate.format(cal.time)
    val displayTime = fmtTime.format(cal.time)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "日期时间",
                style = MaterialTheme.typography.titleSmall,
                color = cs.primary,
                modifier = Modifier.weight(1f)
            )
            listOf(0 to "今天", -1 to "昨天", -2 to "前天").forEach { (offset, label) ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val target = Calendar.getInstance().apply {
                                if (offset != 0) add(Calendar.DAY_OF_YEAR, offset)
                                set(Calendar.HOUR_OF_DAY, cal.get(Calendar.HOUR_OF_DAY))
                                set(Calendar.MINUTE, cal.get(Calendar.MINUTE))
                            }
                            onDateTimeChange(fmtFull.format(target.time))
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    showDatePicker = true
                },
                shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp, topEnd = 4.dp, bottomEnd = 4.dp),
                color = cs.surfaceContainerLowest,
                modifier = Modifier.weight(1.25f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(AirkeyIcons.DateRange, contentDescription = "选择日期", tint = cs.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("日期", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Text(displayDate, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                    }
                }
            }

            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    showTimePicker = true
                },
                shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 18.dp, bottomEnd = 18.dp),
                color = cs.surfaceContainerLowest,
                modifier = Modifier.weight(0.85f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(AirkeyIcons.Schedule, contentDescription = "选择时间", tint = cs.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("时间", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Text(displayTime, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = localDateToUtcMidnightMillis(cal)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            shape = RoundedCornerShape(28.dp),
            confirmButton = {
                TextButton(
                    onClick = {
                        val pickedMs = datePickerState.selectedDateMillis
                        if (pickedMs != null) {
                            val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = pickedMs
                            }
                            val next = parseCourseDateTimeToCalendar(dateTimeText).apply {
                                set(Calendar.YEAR, utc.get(Calendar.YEAR))
                                set(Calendar.MONTH, utc.get(Calendar.MONTH))
                                set(Calendar.DAY_OF_MONTH, utc.get(Calendar.DAY_OF_MONTH))
                            }
                            onDateTimeChange(fmtFull.format(next.time))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("确定", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("取消")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = cs.surfaceContainerHigh,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "选择记录时间（24小时制）",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalIconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            useTimeKeyboardInput = !useTimeKeyboardInput
                        },
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (useTimeKeyboardInput) AirkeyIcons.Schedule else AirkeyIcons.Keyboard,
                            contentDescription = if (useTimeKeyboardInput) "切换时钟表盘" else "切换键盘输入",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (useTimeKeyboardInput) {
                        TimeInput(state = timePickerState)
                    } else {
                        TimePicker(state = timePickerState)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val next = parseCourseDateTimeToCalendar(dateTimeText).apply {
                            set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                            set(Calendar.MINUTE, timePickerState.minute)
                        }
                        onDateTimeChange(fmtFull.format(next.time))
                        showTimePicker = false
                    }
                ) {
                    Text("确定", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("取消")
                }
            }
        )
    }
}

/**
 * 新建按日期归档的「单次临床记录」抽屉（统一服务：病程 / 评估 / 沟通 / 其他）：
 * 统一复用 OrionModalSheet(scrollable = false) + 底部固定主动作按钮。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun AddCourseNoteSheet(
    patient: PatientRecord,
    disease: DiseaseNode,
    stage: RecordStage = RecordStage.COURSE,
    suggestedPreset: ClinicalTemplateCatalog.CourseTypePreset,
    initialAutoAiComm: Boolean = true,
    onAutoAiCommPrefChange: (Boolean) -> Unit = {},
    onConfirm: (
        courseDate: String,
        courseTitle: String,
        templates: List<BlockTemplateNode>,
        customTitles: List<String>,
        autoAiGenerate: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val noun = stage.recordNoun
    val presets = remember(disease, stage) {
        ClinicalTemplateCatalog.presetsForStage(disease, stage)
    }

    var selectedPreset by remember(stage, suggestedPreset.id) { mutableStateOf(suggestedPreset) }
    var courseDate by remember { mutableStateOf(PatientNotesStore.currentCourseDateTimeString()) }
    var courseTitle by remember(stage, suggestedPreset.id) { mutableStateOf(suggestedPreset.title) }
    var autoAiComm by remember(stage) { mutableStateOf(initialAutoAiComm) }
    val supportsAutoAiComm = stage == RecordStage.COMMUNICATION &&
        (selectedPreset.templateKind == "comm_1" || selectedPreset.templateKind == "comm_4")

    val templateBlocks = remember(disease, stage, selectedPreset) {
        ClinicalTemplateCatalog.blocksForDatedPreset(disease, stage, selectedPreset)
    }
    var checkedIds by remember(templateBlocks) {
        mutableStateOf(templateBlocks.map { it.id }.toSet())
    }
    var customDraft by remember { mutableStateOf("") }
    var customTitles by remember { mutableStateOf<List<String>>(emptyList()) }
    var showCustomInput by remember(templateBlocks.isEmpty()) { mutableStateOf(templateBlocks.isEmpty()) }

    val chosenTemplates = remember(templateBlocks, checkedIds) {
        templateBlocks.filter { it.id in checkedIds }
    }
    val totalSelected = chosenTemplates.size + customTitles.size + if (customDraft.trim().isNotEmpty()) 1 else 0
    val triggerAutoAi = supportsAutoAiComm && autoAiComm

    OrionModalSheet(
        onDismiss = onDismiss,
        scrollable = false,
        useImePadding = true,
        spacedBy = 0.dp,
        bottomPadding = 10.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OrionSheetHeader(
                title = "添加${noun}记录",
                subtitle = "${patient.displayTitle} · ${disease.name}",
                icon = AirkeyIcons.EditNote,
                accent = cs.primary
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${noun}类型",
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    presets.forEach { preset ->
                        val active = selectedPreset.id == preset.id
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedPreset = preset
                                courseTitle = preset.title
                            },
                            shape = CircleShape,
                            color = if (active) cs.primaryContainer else cs.surfaceContainerHigh
                        ) {
                            Text(
                                text = preset.title,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                CourseDateTimePickerRow(
                    dateTimeText = courseDate,
                    onDateTimeChange = { courseDate = it }
                )

                OutlinedTextField(
                    value = courseTitle,
                    onValueChange = { courseTitle = it },
                    label = { Text("${noun}标题") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "包含分块（${checkedIds.size + customTitles.size}）",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.primary,
                        modifier = Modifier.weight(1f)
                    )
                    if (templateBlocks.isNotEmpty()) {
                        Text(
                            text = if (checkedIds.isNotEmpty()) "全不选" else "全选",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    checkedIds = if (checkedIds.isNotEmpty()) emptySet() else templateBlocks.map { it.id }.toSet()
                                }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = if (showCustomInput) "收起自定义" else "+ 自定义",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showCustomInput = !showCustomInput }
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }

                if (templateBlocks.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        templateBlocks.forEachIndexed { idx, blk ->
                            val checked = blk.id in checkedIds
                            Surface(
                                onClick = {
                                    checkedIds = if (checked) checkedIds - blk.id else checkedIds + blk.id
                                },
                                shape = segmentedCardShape(idx, templateBlocks.lastIndex, outerCorner = 18.dp, innerCorner = 4.dp),
                                color = if (checked) cs.primaryContainer.copy(alpha = 0.34f) else cs.surfaceContainerLowest,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (checked) AirkeyIcons.CheckBox else AirkeyIcons.CheckBoxOutlineBlank,
                                        contentDescription = null,
                                        tint = if (checked) cs.primary else cs.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(Modifier.width(9.dp))
                                    Text(
                                        text = blk.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "当前类型无内置子分块，可直接创建单块或下方添加自定义分块。",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }

                AnimatedVisibility(visible = showCustomInput || customTitles.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customDraft,
                                onValueChange = { customDraft = it },
                                placeholder = {
                                    Text(
                                        when (stage) {
                                            RecordStage.COURSE -> "如：会诊意见"
                                            RecordStage.ASSESSMENT -> "如：VTE 风险评分"
                                            RecordStage.COMMUNICATION -> "如：家属签字意见"
                                            else -> "如：拟行手术方式"
                                        }
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = {
                                    val clean = customDraft.trim()
                                    if (clean.isNotEmpty()) {
                                        customTitles = customTitles + clean
                                        customDraft = ""
                                    }
                                },
                                enabled = customDraft.trim().isNotEmpty(),
                                shape = CircleShape,
                                color = if (customDraft.trim().isNotEmpty()) cs.primaryContainer else cs.surfaceContainerHigh
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(AirkeyIcons.Add, null, tint = cs.onPrimaryContainer, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text("添加", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.onPrimaryContainer)
                                }
                            }
                        }

                        if (customTitles.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                customTitles.forEachIndexed { idx, ct ->
                                    Surface(shape = CircleShape, color = cs.secondaryContainer) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(ct, style = MaterialTheme.typography.labelMedium, color = cs.onSecondaryContainer)
                                            Spacer(Modifier.width(4.dp))
                                            Icon(
                                                imageVector = AirkeyIcons.Clear,
                                                contentDescription = "移除",
                                                tint = cs.onSecondaryContainer,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        customTitles = customTitles.filterIndexed { i, _ -> i != idx }
                                                    }
                                                    .padding(2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (supportsAutoAiComm) {
                    val isDischargeCommPreset = selectedPreset.templateKind == "comm_4"
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surfaceContainerLowest
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .toggleable(
                                    value = autoAiComm,
                                    role = Role.Switch,
                                    onValueChange = {
                                        autoAiComm = it
                                        onAutoAiCommPrefChange(it)
                                    }
                                )
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AirkeyIcons.AutoAwesome,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(9.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "创建后 AI 自动生成",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = if (isDischargeCommPreset) {
                                        "依据出院记录生成出院前沟通，未配 AI 保留底稿"
                                    } else {
                                        "依据首程/入院生成首次谈话，未配 AI 保留底稿"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(checked = autoAiComm, onCheckedChange = null)
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.25f))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            OrionActionButton(
                text = when {
                    triggerAutoAi -> "创建并 AI 生成沟通"
                    totalSelected == 0 -> "创建本次${noun}（1 块）"
                    else -> "创建本次${noun}（$totalSelected 块）"
                },
                icon = if (triggerAutoAi) AirkeyIcons.AutoAwesome else AirkeyIcons.Add,
                enabled = courseTitle.trim().isNotEmpty(),
                onClick = {
                    val finalCustom = (customTitles + customDraft.trim()).filter { it.isNotEmpty() }
                    onConfirm(courseDate.trim(), courseTitle.trim(), chosenTemplates, finalCustom, triggerAutoAi)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** 修改单次按日期记录（病程 / 评估 / 沟通 / 其他）的日期时间与名称（点选式日期时间） */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EditCourseMetaSheet(
    group: CourseNoteGroup,
    onConfirm: (newDate: String, newTitle: String) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val noun = group.stage.recordNoun
    var dateText by remember(group.groupId) { mutableStateOf(group.dateText) }
    var titleText by remember(group.groupId) { mutableStateOf(group.title) }

    OrionModalSheet(onDismiss = onDismiss, useImePadding = true, spacedBy = 14.dp, bottomPadding = 26.dp) {
        OrionSheetHeader(
            title = "修改${noun}日期与标题",
            subtitle = "点选日期与时间后自动按时间轴排序",
            icon = AirkeyIcons.Edit,
            accent = cs.primary
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CourseDateTimePickerRow(
                dateTimeText = dateText,
                onDateTimeChange = { dateText = it }
            )
            OutlinedTextField(
                value = titleText,
                onValueChange = { titleText = it },
                label = { Text("${noun}标题") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OrionActionButton(
                text = "保存修改",
                icon = AirkeyIcons.Save,
                enabled = titleText.trim().isNotEmpty(),
                onClick = { onConfirm(dateText.trim(), titleText.trim()) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

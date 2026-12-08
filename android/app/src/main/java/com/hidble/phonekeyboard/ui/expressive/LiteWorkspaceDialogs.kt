package com.hidble.phonekeyboard.ui.expressive

import android.content.Context
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontWeight
import com.hidble.phonekeyboard.BlockTitleMode
import com.hidble.phonekeyboard.BoardLinkSnapshot
import com.hidble.phonekeyboard.DangerAction
import com.hidble.phonekeyboard.LiteWorkspaceViewModel
import com.hidble.phonekeyboard.PatientMetaMode
import com.hidble.phonekeyboard.PatientNotesStore
import com.hidble.phonekeyboard.PatientRecord
import com.hidble.phonekeyboard.PatientWorkspaceState
import com.hidble.phonekeyboard.PcClipboardStore
import com.hidble.phonekeyboard.PendingAiFillConfirm
import com.hidble.phonekeyboard.ReceivedClipboardItem
import com.hidble.phonekeyboard.TemplateSubSheet
import com.hidble.phonekeyboard.clinical.AiPolishConfig
import com.hidble.phonekeyboard.clinical.AiPolishStore
import com.hidble.phonekeyboard.clinical.ClinicalTemplateStore
import com.hidble.phonekeyboard.clinical.DepartmentNode
import com.hidble.phonekeyboard.clinical.DiseaseNode
import com.hidble.phonekeyboard.clinical.ExternalAiRelayHelper

/**
 * 工作台统一底部抽屉与确认弹窗宿主（从 LiteKeyboardActivity 抽离，纯 UI 编排、零逻辑变更）。
 */
@Composable
fun LiteWorkspaceDialogsHost(
    context: Context,
    vm: LiteWorkspaceViewModel,
    boardState: BoardLinkSnapshot,
    patientState: PatientWorkspaceState,
    activePatient: PatientRecord?,
    activeDept: DepartmentNode?,
    activeDisease: DiseaseNode?,
    departments: List<DepartmentNode>,
    minimalMode: Boolean,
    unicodeMode: Int,
    speedLevel: Int,
    asciiAltEnabled: Boolean,
    autoSwitchEncodingEnabled: Boolean,
    effectiveDetectedOs: String?,
    instantPasteEnabled: Boolean,
    singleLineSafeEnabled: Boolean,
    keyRollingEnabled: Boolean = false,
    phrases: List<String>,
    offlineOptions: List<OfflineScriptOption>,
    outputProgress: OutputProgressState,
    aiConfig: AiPolishConfig,
    onSelectUnicodeMode: (Int) -> Unit,
    onRememberWinPreferredMode: (Int) -> Unit = {},
    onChangeSpeed: (Int) -> Unit,
    onToggleAutoSwitchEncoding: (Boolean) -> Unit,
    onToggleInstantPaste: (Boolean) -> Unit,
    onToggleSingleLineSafe: (Boolean) -> Unit,
    onMarkPcGuideCompleted: () -> Unit = {},
    onOpenConnection: () -> Unit,
    onSwitchToTab: (Int) -> Unit,
    onCopyOfflineScriptSource: (OfflineScriptOption) -> Unit,
    onCopyClipboardItem: (ReceivedClipboardItem) -> Unit,
    onHandleInboxFill: (ReceivedClipboardItem) -> Unit,
    onSavePhrases: (List<String>) -> Unit,
    onReadClipboardText: () -> String,
    onOpenAiSettings: () -> Unit,
    onApplySharedToEditingBlock: (cleanedText: String, append: Boolean) -> Unit,
    onApplySharedToQuickInput: (cleanedText: String) -> Unit,
    onSaveSharedAsNewBlock: (cleanedText: String) -> Unit,
    onShowToast: (String, Boolean) -> Unit,
    onFinishActivity: () -> Unit
) {
    if (vm.showQuickModeSheet) {
        QuickModeSpeedSheet(
            unicodeMode = unicodeMode,
            speedLevel = speedLevel,
            autoSwitchEncodingEnabled = autoSwitchEncodingEnabled,
            detectedHostOs = effectiveDetectedOs,
            instantPasteEnabled = instantPasteEnabled,
            singleLineSafeEnabled = singleLineSafeEnabled,
            pcPasteReady = boardState.pcPasteReady,
            pcHelperOs = boardState.pcHelperOs,
            boardHookUnsupported = boardState.connected && boardState.supportsHookMode == false,
            onSelectUnicodeMode = onSelectUnicodeMode,
            onChangeSpeed = onChangeSpeed,
            onToggleAutoSwitchEncoding = onToggleAutoSwitchEncoding,
            onToggleInstantPaste = onToggleInstantPaste,
            onToggleSingleLineSafe = onToggleSingleLineSafe,
            onOpenHookScript = {
                vm.showQuickModeSheet = false
                vm.offlineDeployInitialOptionId = null
                vm.showOfflineDeploySheet = true
            },
            onDismiss = { vm.showQuickModeSheet = false }
        )
    }

    if (vm.showOfflineDeploySheet) {
        PcSetupWizardSheet(
            options = offlineOptions,
            speedLevel = speedLevel,
            boardState = boardState,
            detectedHostOs = effectiveDetectedOs,
            initialOptionId = vm.offlineDeployInitialOptionId,
            gbkTesting = vm.outputController.gbkProbeActive,
            onTestGbkSample = { onResult ->
                vm.outputController.sendGbkProbeSample(
                    context = context,
                    speedLevel = speedLevel,
                    restoreUnicodeMode = unicodeMode,
                    restoreAsciiAltEnabled = asciiAltEnabled,
                    restoreKeyRollingEnabled = keyRollingEnabled,
                    onNotConnected = onOpenConnection,
                    onResult = onResult
                )
            },
            onCancelGbkProbe = { vm.outputController.cancelGbkProbe() },
            onUseGbkDirectly = {
                onRememberWinPreferredMode(com.hidble.phonekeyboard.TypingEngine.MODE_GBK)
                onSelectUnicodeMode(com.hidble.phonekeyboard.TypingEngine.MODE_GBK)
                vm.showOfflineDeploySheet = false
                vm.offlineDeployInitialOptionId = null
                onShowToast("已切为 Windows · GBK，直接发送文字即可", false)
            },
            onStartDeploy = { opt ->
                val isHookScript = opt.id == "win_hook" || opt.id == "mac_hook"
                vm.outputController.launchOfflineScriptDeploy(
                    context = context,
                    option = opt,
                    unicodeMode = unicodeMode,
                    speedLevel = speedLevel,
                    asciiAltEnabled = asciiAltEnabled,
                    keyRollingEnabled = keyRollingEnabled,
                    postDeployUnicodeMode = if (isHookScript) com.hidble.phonekeyboard.TypingEngine.MODE_HOOK else null,
                    onPostDeployModeApplied = { nextMode ->
                        vm.emitApplyUnicodeMode(
                            mode = nextMode,
                            rememberWinPreferred = (opt.id == "win_hook" && nextMode == com.hidble.phonekeyboard.TypingEngine.MODE_HOOK)
                        )
                    },
                    onNotConnected = onOpenConnection,
                    onBeforeStart = {
                        onMarkPcGuideCompleted()
                        vm.showOfflineDeploySheet = false
                        vm.offlineDeployInitialOptionId = null
                        vm.expandedBlockTarget = null
                        vm.inspectingPatientId = null
                        vm.showMinimalFullscreenEditor = false
                        onSwitchToTab(LiteTabs.INPUT)
                    },
                    onToast = vm::emitToast
                )
            },
            onCopySource = { opt ->
                onCopyOfflineScriptSource(opt)
                if (opt.id == "win_hook") {
                    onRememberWinPreferredMode(com.hidble.phonekeyboard.TypingEngine.MODE_HOOK)
                }
                onMarkPcGuideCompleted()
                vm.showOfflineDeploySheet = false
                vm.offlineDeployInitialOptionId = null
            },
            onMarkGuideCompleted = onMarkPcGuideCompleted,
            onDismiss = {
                vm.outputController.cancelGbkProbe()
                vm.showOfflineDeploySheet = false
                vm.offlineDeployInitialOptionId = null
            }
        )
    }

    vm.outputController.debugReportState?.let { report ->
        DebugDiagnosticsSheet(
            report = report,
            onCopyReport = {
                PcClipboardStore.copyToSystemClipboard(
                    context,
                    "${report.formattedText}\n\nRAW: ${report.raw}"
                )
                onShowToast("已复制硬件诊断报告", false)
            },
            onDismiss = { vm.outputController.debugReportState = null }
        )
    }

    vm.inspectingClipItem?.let { item ->
        ClipboardDetailSheet(
            item = item,
            fillLabel = if (minimalMode) "填入输入" else "存为新块",
            onCopy = {
                onCopyClipboardItem(item)
                vm.inspectingClipItem = null
            },
            onFill = {
                vm.inspectingClipItem = null
                onHandleInboxFill(item)
            },
            onDelete = {
                PcClipboardStore.deleteItem(context, item.id)
                vm.inspectingClipItem = null
                onShowToast("已删除记录", false)
            },
            onDismiss = { vm.inspectingClipItem = null }
        )
    }

    vm.phraseEditorIndex?.let { idx ->
        PhraseEditorSheet(
            editingIndex = idx,
            initialText = if (idx >= 0) phrases.getOrNull(idx).orEmpty() else "",
            onSave = { saved ->
                val next = phrases.toMutableList()
                if (idx in next.indices) next[idx] = saved else next.add(saved)
                onSavePhrases(next)
                vm.phraseEditorIndex = null
                onShowToast("常用语已保存", false)
            },
            onDelete = if (idx in phrases.indices) {
                {
                    val next = phrases.toMutableList()
                    next.removeAt(idx)
                    onSavePhrases(next)
                    vm.phraseEditorIndex = null
                    onShowToast("常用语已删除", false)
                }
            } else null,
            onDismiss = { vm.phraseEditorIndex = null }
        )
    }

    if (vm.showPatientSwitcher) {
        QuickPatientSwitcherSheet(
            patients = patientState.patients,
            departments = departments,
            activePatientId = activePatient?.id.orEmpty(),
            onSelect = { chosen ->
                PatientNotesStore.selectPatient(context, chosen.id)
                vm.expandedCourseGroupId = null
                vm.showPatientSwitcher = false
            },
            onEditPatient = { target ->
                vm.showPatientSwitcher = false
                vm.patientMetaSheetMode = PatientMetaMode.Edit(target)
            },
            onCreateNew = {
                vm.showPatientSwitcher = false
                vm.patientMetaSheetMode = PatientMetaMode.Create(switchToInputAfter = true)
            },
            onDismiss = { vm.showPatientSwitcher = false }
        )
    }

    vm.templateSubSheet?.let { sub ->
        when (sub) {
            is TemplateSubSheet.EditDepartment -> DepartmentEditSheet(
                editingDept = sub.dept,
                departments = departments,
                onConfirmCreate = { name, cloneFromId ->
                    val created = ClinicalTemplateStore.createDepartment(
                        context = context,
                        name = name,
                        cloneFromDepartmentId = cloneFromId
                    )
                    vm.pickerDeptId = created.id
                    val firstDis = created.diseases.firstOrNull { it.isGeneral } ?: created.diseases.firstOrNull()
                    vm.pickerDiseaseId = firstDis?.id.orEmpty()
                    vm.pickerCategoryId = firstDis?.categories?.firstOrNull()?.id.orEmpty()
                    vm.templateSubSheet = null
                    onShowToast("已创建科室「${created.name}」", false)
                },
                onConfirmRename = { deptId, newName ->
                    ClinicalTemplateStore.renameDepartment(context, deptId, newName)
                    vm.templateSubSheet = null
                    onShowToast("科室已更名为「$newName」", false)
                },
                onDismiss = { vm.templateSubSheet = null }
            )

            is TemplateSubSheet.EditDisease -> DiseaseEditSheet(
                targetDept = sub.dept,
                editingDisease = sub.disease,
                allDepartments = departments,
                onConfirmCreate = { name, cloneDeptId, cloneDiseaseId ->
                    val created = ClinicalTemplateStore.createDisease(
                        context = context,
                        targetDeptId = sub.dept.id,
                        diseaseName = name,
                        cloneFromDeptId = cloneDeptId,
                        cloneFromDiseaseId = cloneDiseaseId
                    )
                    vm.pickerDeptId = sub.dept.id
                    vm.pickerDiseaseId = created.id
                    vm.pickerCategoryId = created.categories.firstOrNull()?.id.orEmpty()
                    vm.templateSubSheet = null
                    onShowToast("已新增疾病谱「${created.name}」", false)
                },
                onConfirmRename = { newName ->
                    val target = sub.disease
                    if (target != null) {
                        ClinicalTemplateStore.renameDisease(
                            context,
                            sub.dept.id,
                            target.id,
                            newName
                        )
                        onShowToast("疾病谱已更名为「$newName」", false)
                    }
                    vm.templateSubSheet = null
                },
                onDismiss = { vm.templateSubSheet = null }
            )

            is TemplateSubSheet.EditCategory -> CreateDocCategorySheet(
                deptName = sub.dept.name,
                diseaseName = sub.disease.name,
                editingCategory = sub.editingCategory,
                onConfirm = { title, deadlineHint, stage ->
                    val existing = sub.editingCategory
                    if (existing == null) {
                        val created = ClinicalTemplateStore.createDocCategory(
                            context = context,
                            deptId = sub.dept.id,
                            diseaseId = sub.disease.id,
                            title = title,
                            deadlineHint = deadlineHint,
                            stage = stage
                        )
                        vm.pickerCategoryId = created.id
                        onShowToast("已新增文书分类「${created.title}」", false)
                    } else {
                        ClinicalTemplateStore.renameDocCategory(
                            context = context,
                            deptId = sub.dept.id,
                            diseaseId = sub.disease.id,
                            categoryId = existing.id,
                            newTitle = title,
                            newDeadlineHint = deadlineHint
                        )
                        onShowToast("文书分类已更名为「$title」", false)
                    }
                    vm.templateSubSheet = null
                },
                onDismiss = { vm.templateSubSheet = null }
            )

            is TemplateSubSheet.EditBlock -> EditBlockTemplateSheet(
                categoryTitle = sub.category.title,
                defaultStage = sub.category.stage,
                editingBlock = sub.block,
                onSave = { title, stage, promptText, prefillContent, aiSceneMode, aiContextFlags ->
                    ClinicalTemplateStore.upsertBlockTemplate(
                        context = context,
                        deptId = sub.dept.id,
                        diseaseId = sub.disease.id,
                        categoryId = sub.category.id,
                        blockId = sub.block?.id,
                        title = title,
                        stage = stage,
                        promptText = promptText,
                        prefillContent = prefillContent,
                        aiSceneMode = aiSceneMode,
                        aiContextFlags = aiContextFlags
                    )
                    vm.templateSubSheet = null
                    onShowToast("模板块「$title」已保存", false)
                },
                onDelete = sub.block?.let { existing ->
                    {
                        ClinicalTemplateStore.deleteBlockTemplate(
                            context = context,
                            deptId = sub.dept.id,
                            diseaseId = sub.disease.id,
                            categoryId = sub.category.id,
                            blockId = existing.id
                        )
                        vm.templateSubSheet = null
                        onShowToast("已删除模板块「${existing.title}」", false)
                    }
                },
                onDismiss = { vm.templateSubSheet = null }
            )
        }
    }

    val addStage = vm.addDatedRecordStage
    if (addStage != null && activePatient != null && activeDisease != null) {
        AddCourseNoteSheet(
            patient = activePatient,
            disease = activeDisease,
            stage = addStage,
            suggestedPreset = PatientNotesStore.nextSuggestedPresetForStage(activePatient, activeDisease, addStage),
            initialAutoAiComm = AiPolishStore.isAutoAiCommEnabled(context),
            onAutoAiCommPrefChange = { enabled ->
                AiPolishStore.setAutoAiCommEnabled(context, enabled)
            },
            onConfirm = { recordDate, recordTitle, templates, customTitles, autoAiGenerate ->
                val (newGroupId, created) = PatientNotesStore.addDatedNoteGroup(
                    context = context,
                    patientId = activePatient.id,
                    stage = addStage,
                    recordDate = recordDate,
                    recordTitle = recordTitle,
                    templates = templates,
                    customTitles = customTitles
                )
                vm.addDatedRecordStage = null
                vm.selectedWorkspaceStage = addStage
                if (autoAiGenerate && activeDept != null) {
                    vm.expandedCourseGroupId = newGroupId
                    vm.triggerAutoAiForNewCommGroup(
                        context = context,
                        patientId = activePatient.id,
                        deptDiseaseLabel = "${activeDept.name} · ${activeDisease.name}",
                        groupId = newGroupId
                    )
                } else {
                    vm.expandedCourseGroupId = null
                    onShowToast("已添加${addStage.recordNoun}「$recordTitle」（${created.size} 块），点击折叠卡片即可展开录入", false)
                }
            },
            onDismiss = { vm.addDatedRecordStage = null }
        )
    }

    vm.editingCourseGroup?.let { (pid, grp) ->
        EditCourseMetaSheet(
            group = grp,
            onConfirm = { newDate, newTitle ->
                PatientNotesStore.updateCourseMeta(
                    context = context,
                    patientId = pid,
                    courseGroupId = grp.groupId,
                    newDate = newDate,
                    newTitle = newTitle,
                    stage = grp.stage
                )
                vm.editingCourseGroup = null
                onShowToast("${grp.stage.recordNoun}日期与标题已更新", false)
            },
            onDismiss = { vm.editingCourseGroup = null }
        )
    }

    vm.blockTitleSheetMode?.let { mode ->
        BlockTitleSheet(
            isRename = mode is BlockTitleMode.Rename,
            initialTitle = (mode as? BlockTitleMode.Rename)?.currentTitle.orEmpty(),
            initialStage = when (mode) {
                is BlockTitleMode.Add -> mode.defaultStage
                is BlockTitleMode.Rename -> mode.currentStage
            },
            lockedToCourseTitle = (mode as? BlockTitleMode.Add)?.courseTitle?.takeIf { it.isNotBlank() },
            onConfirm = { newTitle, newStage ->
                when (mode) {
                    is BlockTitleMode.Add -> {
                        val created = PatientNotesStore.addBlock(
                            context = context,
                            patientId = mode.patientId,
                            title = newTitle,
                            stage = newStage,
                            courseGroupId = mode.courseGroupId,
                            courseDate = mode.courseDate,
                            courseTitle = mode.courseTitle
                        )
                        if (created.stage.isDatedMultiRecord && created.courseGroupId.isNotBlank()) {
                            vm.expandedCourseGroupId = created.courseGroupId
                        }
                        vm.blockTitleSheetMode = null
                        vm.expandedBlockTarget = mode.patientId to created.id
                    }
                    is BlockTitleMode.Rename -> {
                        PatientNotesStore.updateBlock(
                            context = context,
                            patientId = mode.patientId,
                            blockId = mode.blockId,
                            title = newTitle,
                            stage = newStage
                        )
                        vm.blockTitleSheetMode = null
                        onShowToast("信息块已更新", false)
                    }
                }
            },
            onDismiss = { vm.blockTitleSheetMode = null }
        )
    }

    vm.patientMetaSheetMode?.let { mode ->
        val (sugCode, sugBed) = if (mode is PatientMetaMode.Create) {
            PatientNotesStore.nextSuggestedIdentity(context)
        } else {
            "" to ""
        }
        PatientMetaSheet(
            editingPatient = (mode as? PatientMetaMode.Edit)?.patient,
            departments = departments,
            suggestedCode = sugCode,
            suggestedBed = sugBed,
            onConfirm = { code, bed, note, deptId, diseaseId ->
                when (mode) {
                    is PatientMetaMode.Create -> {
                        val created = PatientNotesStore.createPatient(
                            context = context,
                            code = code,
                            bedNumber = bed,
                            note = note,
                            departmentId = deptId,
                            diseaseId = diseaseId,
                            allowBlankBed = true
                        )
                        vm.patientMetaSheetMode = null
                        vm.selectedWorkspaceStage = null
                        vm.expandedCourseGroupId = null
                        onShowToast("已新建「${created.displayTitle}」", false)
                        if (mode.switchToInputAfter) {
                            onSwitchToTab(LiteTabs.INPUT)
                        }
                    }
                    is PatientMetaMode.Edit -> {
                        PatientNotesStore.updatePatientMeta(
                            context = context,
                            patientId = mode.patient.id,
                            code = code,
                            bedNumber = bed,
                            note = note,
                            departmentId = deptId,
                            diseaseId = diseaseId
                        )
                        vm.patientMetaSheetMode = null
                        onShowToast("患者信息已更新", false)
                    }
                }
            },
            onDismiss = { vm.patientMetaSheetMode = null }
        )
    }

    vm.pendingDangerAction?.let { action ->
        when (action) {
            is DangerAction.DeleteBlock -> ConfirmDangerDialog(
                title = "删除信息块「${action.block.title}」",
                message = "该块包含 ${action.block.content.length} 字，删除后不可恢复，确定删除？",
                confirmLabel = "删除",
                onConfirm = {
                    PatientNotesStore.deleteBlock(context, action.patientId, action.block.id)
                    vm.onBlocksRemoved(action.patientId, setOf(action.block.id))
                    vm.pendingDangerAction = null
                    onShowToast("已删除信息块", false)
                },
                onDismiss = { vm.pendingDangerAction = null }
            )

            is DangerAction.DeleteCourseGroup -> {
                val noun = action.group.stage.recordNoun
                ConfirmDangerDialog(
                    title = "删除${noun}「${action.group.title}」",
                    message = "将连同本次${noun}（${action.group.dateText}）下全部 ${action.group.blocks.size} 个分块（共 ${action.group.totalChars} 字）一起删除，确定继续？",
                    confirmLabel = "删除${noun}",
                    onConfirm = {
                        PatientNotesStore.deleteCourseGroup(
                            context,
                            action.patientId,
                            action.group.groupId
                        )
                        if (vm.expandedCourseGroupId == action.group.groupId) {
                            vm.expandedCourseGroupId = null
                        }
                        vm.onBlocksRemoved(action.patientId, action.group.blocks.map { it.id }.toSet())
                        vm.pendingDangerAction = null
                        onShowToast("已删除本次${noun}记录", false)
                    },
                    onDismiss = { vm.pendingDangerAction = null }
                )
            }

            is DangerAction.DeletePatient -> ConfirmDangerDialog(
                title = "删除患者「${action.patient.displayTitle}」",
                message = "将连同其下全部 ${action.patient.blocks.size} 个信息块（共 ${action.patient.totalChars} 字）永久删除，确定继续？",
                confirmLabel = "删除患者",
                onConfirm = {
                    PatientNotesStore.deletePatient(context, action.patient.id)
                    vm.onPatientRemoved(action.patient.id)
                    vm.pendingDangerAction = null
                    onShowToast("已删除患者记录", false)
                },
                onDismiss = { vm.pendingDangerAction = null }
            )

            DangerAction.ClearAllPatients -> ConfirmDangerDialog(
                title = "清空全部患者档案",
                message = "确定清空本机全部患者与分块资料？建议先点击导出 .md 备份。",
                confirmLabel = "清空全部",
                onConfirm = {
                    PatientNotesStore.clearAllPatients(context)
                    vm.onAllPatientsCleared()
                    vm.pendingDangerAction = null
                    onShowToast("已清空全部患者档案", false)
                },
                onDismiss = { vm.pendingDangerAction = null }
            )

            is DangerAction.DeleteDepartment -> ConfirmDangerDialog(
                title = "删除科室「${action.dept.name}」",
                message = "将连同该科室下的全部疾病谱与模板一起删除（不影响已录入的患者病历），确定删除？",
                confirmLabel = "删除科室",
                onConfirm = {
                    ClinicalTemplateStore.deleteDepartment(context, action.dept.id)
                    vm.sanitizePickerSelection(ClinicalTemplateStore.departments.value)
                    vm.pendingDangerAction = null
                    onShowToast("已删除科室「${action.dept.name}」", false)
                },
                onDismiss = { vm.pendingDangerAction = null }
            )

            is DangerAction.DeleteDisease -> ConfirmDangerDialog(
                title = "删除疾病谱「${action.disease.name}」",
                message = "将从「${action.dept.name}」中删除该疾病谱模板（不影响已录入的患者病历），确定删除？",
                confirmLabel = "删除病种",
                onConfirm = {
                    ClinicalTemplateStore.deleteDisease(context, action.dept.id, action.disease.id)
                    vm.sanitizePickerSelection(ClinicalTemplateStore.departments.value)
                    vm.pendingDangerAction = null
                    onShowToast("已删除疾病谱「${action.disease.name}」", false)
                },
                onDismiss = { vm.pendingDangerAction = null }
            )

            is DangerAction.DeleteDocCategory -> ConfirmDangerDialog(
                title = "删除文书分类「${action.category.title}」",
                message = "将从「${action.disease.name}」中删除该文书分类及其下模板块，确定删除？",
                confirmLabel = "删除分类",
                onConfirm = {
                    ClinicalTemplateStore.deleteDocCategory(
                        context,
                        action.dept.id,
                        action.disease.id,
                        action.category.id
                    )
                    vm.sanitizePickerSelection(ClinicalTemplateStore.departments.value)
                    vm.pendingDangerAction = null
                    onShowToast("已删除文书分类「${action.category.title}」", false)
                },
                onDismiss = { vm.pendingDangerAction = null }
            )
        }
    }

    vm.pendingAiFillConfirm?.let { req ->
        when (req) {
            is PendingAiFillConfirm.GroupSingleBlockGenerate -> {
                AlertDialog(
                    onDismissRequest = { vm.pendingAiFillConfirm = null },
                    title = { Text("「${req.group.title}」已有手改正文") },
                    text = {
                        Text("当前已录入 ${req.targetBlock.content.length} 字，为防误覆盖，是否依据最新病历重新生成并替换？（支持一键撤销还原）")
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            vm.pendingAiFillConfirm = null
                            vm.executeGroupSingleBlockAiGenerate(
                                context,
                                req.patientId,
                                req.deptDiseaseLabel,
                                req.group,
                                req.targetBlock,
                                forceExternalPicker = req.forceExternalPicker
                            )
                        }) {
                            Text("覆盖重生成", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { vm.pendingAiFillConfirm = null }) {
                            Text("取消")
                        }
                    }
                )
            }

            is PendingAiFillConfirm.BlockConflict -> {
                AlertDialog(
                    onDismissRequest = { vm.pendingAiFillConfirm = null },
                    title = { Text("「${req.blockTitle}」期间已被手改") },
                    text = {
                        Text("AI 处理期间检测到您修改了该分块（当前 ${req.manualContent.length} 字，AI 结果 ${req.aiResult.length} 字）。为防止丢失手改，请选择保留手改或采用 AI 结果（采用后仍可一键撤销）。")
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            vm.pendingAiFillConfirm = null
                            vm.applyConflictAiBlockResult(context, req)
                        }) {
                            Text("采用 AI 结果", fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            vm.pendingAiFillConfirm = null
                            onShowToast("已保留您的手改内容", false)
                        }) {
                            Text("保留手改")
                        }
                    }
                )
            }

            is PendingAiFillConfirm.AdmissionParse,
            is PendingAiFillConfirm.FirstCourseGenerate -> {
                val (titleText, bodyText) = when (req) {
                    is PendingAiFillConfirm.AdmissionParse ->
                        "已有 ${req.filledCount} 个入院分块包含正文" to
                            "为避免覆盖您已手改的内容，可选择「仅填空白块」，或「覆盖全部重填」（支持增量一键撤销）。"
                    is PendingAiFillConfirm.FirstCourseGenerate ->
                        "首程已有 ${req.filledCount} 个核心分块包含正文" to
                            "可选择「仅填空白块」保护已有文字，或「覆盖全部重填」（优先对齐入院初步诊断、不改诊疗计划，支持增量一键撤销）。"
                    else -> "" to ""
                }
                AlertDialog(
                    onDismissRequest = { vm.pendingAiFillConfirm = null },
                    title = { Text(titleText) },
                    text = { Text(bodyText) },
                    confirmButton = {
                        TextButton(onClick = {
                            vm.pendingAiFillConfirm = null
                            when (req) {
                                is PendingAiFillConfirm.AdmissionParse ->
                                    vm.executeAdmissionAiParse(
                                        context,
                                        req.patientId,
                                        req.deptDiseaseLabel,
                                        req.rawCapture,
                                        req.templates,
                                        overwriteExisting = false,
                                        forceExternalPicker = req.forceExternalPicker
                                    )
                                is PendingAiFillConfirm.FirstCourseGenerate ->
                                    vm.executeFirstCourseAiGenerate(
                                        context,
                                        req.patientId,
                                        req.deptDiseaseLabel,
                                        req.group,
                                        req.admissionSummary,
                                        overwriteExisting = false,
                                        forceExternalPicker = req.forceExternalPicker
                                    )
                                else -> Unit
                            }
                        }) {
                            Text("仅填空白块", fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        Row {
                            TextButton(onClick = { vm.pendingAiFillConfirm = null }) {
                                Text("取消")
                            }
                            TextButton(onClick = {
                                vm.pendingAiFillConfirm = null
                                when (req) {
                                    is PendingAiFillConfirm.AdmissionParse ->
                                        vm.executeAdmissionAiParse(
                                            context,
                                            req.patientId,
                                            req.deptDiseaseLabel,
                                            req.rawCapture,
                                            req.templates,
                                            overwriteExisting = true,
                                            forceExternalPicker = req.forceExternalPicker
                                        )
                                    is PendingAiFillConfirm.FirstCourseGenerate ->
                                        vm.executeFirstCourseAiGenerate(
                                            context,
                                            req.patientId,
                                            req.deptDiseaseLabel,
                                            req.group,
                                            req.admissionSummary,
                                            overwriteExisting = true,
                                            forceExternalPicker = req.forceExternalPicker
                                        )
                                    else -> Unit
                                }
                            }) {
                                Text("覆盖重填", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                )
            }
        }
    }

    vm.pendingTemplateImportPreview?.let { preview ->
        val conflictList = preview.conflictingDeptNames.take(4).joinToString("、") +
            if (preview.conflictingDeptNames.size > 4) " 等 ${preview.conflictingDeptNames.size} 个科室" else ""
        AlertDialog(
            onDismissRequest = { vm.pendingTemplateImportPreview = null },
            title = { Text("导入模板与现有科室冲突") },
            text = {
                Text("待导入的 ${preview.departments.size} 个科室中，以下科室已存在：$conflictList。\n请选择「另存为副本」保留现有模板，或「覆盖同名科室」。")
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.confirmTemplateImport(
                        context,
                        com.hidble.phonekeyboard.clinical.TemplateImportConflictPolicy.COPY_AS_NEW
                    )
                }) {
                    Text("另存为副本", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { vm.pendingTemplateImportPreview = null }) {
                        Text("取消")
                    }
                    TextButton(onClick = {
                        vm.confirmTemplateImport(
                            context,
                            com.hidble.phonekeyboard.clinical.TemplateImportConflictPolicy.OVERWRITE
                        )
                    }) {
                        Text("覆盖同名", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                }
            }
        )
    }

    if (vm.showClearInboxConfirm) {
        ClearInboxConfirmDialog(
            onConfirm = {
                PcClipboardStore.clearHistory(context)
                vm.showClearInboxConfirm = false
                onShowToast("已清空历史记录", false)
            },
            onDismiss = { vm.showClearInboxConfirm = false }
        )
    }

    vm.pendingExternalAiPickerRequest?.let { req ->
        val installedMap = remember(req.promptText) { ExternalAiRelayHelper.installedStates(context) }
        ExternalAiAppPickerSheet(
            request = req,
            installedMap = installedMap,
            defaultRelayApp = aiConfig.externalAiApp,
            apiModelName = if (aiConfig.isApiConfigured) aiConfig.model else null,
            onSelectChoice = { choice ->
                vm.handleExternalAiPickerChoice(context, choice)
            },
            onOpenAiSettings = onOpenAiSettings,
            onDismiss = { vm.pendingExternalAiPickerRequest = null }
        )
    }

    vm.pendingExternalAiReturn?.let { preview ->
        ExternalAiRelayReturnSheet(
            preview = preview,
            onRefreshClipboard = {
                val clip = onReadClipboardText()
                vm.openExternalAiReturnFromClipboard(clip)
            },
            onConfirmApply = { editedPlain, overwriteOverride ->
                vm.applyExternalAiReturn(
                    context = context,
                    editedPlainText = editedPlain,
                    overwriteExistingOverride = overwriteOverride
                )
            },
            onDismissKeepWaiting = { vm.dismissExternalAiReturn(rememberClipAsDismissed = true) },
            onCancelRelay = { vm.cancelPendingExternalAiRelay() }
        )
    }

    vm.incomingStandaloneShareText?.let { sharedText ->
        val editingBlockTitle = vm.expandedBlockTarget?.let { (pid, bid) ->
            patientState.patients.firstOrNull { it.id == pid }
                ?.blocks?.firstOrNull { it.id == bid }?.title
        }
        IncomingSharedTextSheet(
            rawSharedText = sharedText,
            editingBlockTitle = editingBlockTitle,
            activePatientTitle = activePatient?.displayTitle,
            minimalMode = minimalMode,
            onApplyToEditingBlock = { cleaned, append ->
                vm.incomingStandaloneShareText = null
                onApplySharedToEditingBlock(cleaned, append)
            },
            onFillToQuickInput = { cleaned ->
                vm.incomingStandaloneShareText = null
                onApplySharedToQuickInput(cleaned)
            },
            onSaveAsNewPatientBlock = { cleaned ->
                vm.incomingStandaloneShareText = null
                onSaveSharedAsNewBlock(cleaned)
            },
            onDismiss = { vm.incomingStandaloneShareText = null }
        )
    }

    if (vm.showDevlogDigestSheet) {
        val versionLabel = remember(context) {
            val raw = runCatching {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName
            }.getOrNull().orEmpty()
            if (raw.isBlank()) "v4.10.0" else "v${raw.substringBefore('-')}"
        }
        DevlogDigestSheet(
            appVersionLabel = versionLabel,
            onDismiss = { vm.showDevlogDigestSheet = false }
        )
    }

    if (vm.showStopOutputBackDialog) {
        AlertDialog(
            onDismissRequest = { vm.showStopOutputBackDialog = false },
            title = { Text("正在向电脑输入中") },
            text = {
                Text("当前已输入 ${outputProgress.sent}/${outputProgress.total} ${outputProgress.unitLabel}，退出应用会中止传输。确定急停并退出？")
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.showStopOutputBackDialog = false
                    vm.outputController.stopOutput("已急停并退出")
                    onFinishActivity()
                }) {
                    Text("急停并退出", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.showStopOutputBackDialog = false }) {
                    Text("继续输入")
                }
            }
        )
    }
}

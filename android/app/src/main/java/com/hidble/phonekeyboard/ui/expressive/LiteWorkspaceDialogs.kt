package com.hidble.phonekeyboard.ui.expressive

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.hidble.phonekeyboard.clinical.RecordStage

/**
 * 工作台统一底部抽屉与确认弹窗宿主（从 LiteKeyboardActivity 抽离，纯 UI 编排、零逻辑变更）。
 */
@Composable
fun LiteWorkspaceDialogsHost(
    context: Context,
    vm: LiteWorkspaceViewModel,
    boardState: BoardLinkSnapshot,
    phoneHidConnected: Boolean = false,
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
    onSwitchToGbkAndSend: (rawText: String, taskTitle: String, trackPatientId: String?, trackBlockIds: List<String>) -> Unit = { _, _, _, _ -> },
    onConfirmHookFallbackSend: (rawText: String, taskTitle: String, trackPatientId: String?, trackBlockIds: List<String>) -> Unit = { _, _, _, _ -> },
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
    onSaveInboxImageToGallery: (ReceivedClipboardItem) -> Unit = {},
    onShareInboxImage: (ReceivedClipboardItem) -> Unit = {},
    onSendVisionTextToPc: (String) -> Unit = {},
    inboxItems: List<ReceivedClipboardItem> = emptyList(),
    onTakePhotoForClinicalIntake: (com.hidble.phonekeyboard.ClinicalIntakeTarget) -> Unit = {},
    onPickGalleryForClinicalIntake: (com.hidble.phonekeyboard.ClinicalIntakeTarget) -> Unit = {},
    onTakePhotoForVisionSheet: () -> Unit = {},
    onPickGalleryForVisionSheet: () -> Unit = {},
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
            onSelectUnicodeMode = { mode ->
                if (effectiveDetectedOs == "WIN" && mode == com.hidble.phonekeyboard.TypingEngine.MODE_GBK) {
                    onRememberWinPreferredMode(mode)
                }
                onSelectUnicodeMode(mode)
            },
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
            phoneHidConnected = phoneHidConnected,
            hasActiveOutput = outputProgress.active || (vm.outputController.isOutputActive && !vm.outputController.gbkProbeActive),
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
            onForceStopOutput = { vm.outputController.stopOutput("已停止上一次输出任务") },
            onOpenConnection = onOpenConnection,
            onUseGbkDirectly = {
                onRememberWinPreferredMode(com.hidble.phonekeyboard.TypingEngine.MODE_GBK)
                onSelectUnicodeMode(com.hidble.phonekeyboard.TypingEngine.MODE_GBK)
                vm.showOfflineDeploySheet = false
                vm.offlineDeployInitialOptionId = null
                onShowToast("已切为 Windows · GBK，直接发送文字即可", false)
            },
            onStartDeploy = { opt ->
                val isHookScript = opt.id == "win_hook" || opt.id == "mac_hook"
                var blockReason: String? = null
                val started = vm.outputController.launchOfflineScriptDeploy(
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
                            rememberWinPreferred = false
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
                        vm.showAiSettingsScreen = false
                        vm.showRuntimeLogScreen = false
                        vm.templatePickerMode = null
                        onSwitchToTab(LiteTabs.INPUT)
                    },
                    onToast = vm::emitToast,
                    onBlocked = { reason -> blockReason = reason }
                )
                if (started) null else (blockReason ?: "当前状态无法开始传输，请检查蓝牙与 USB 连接")
            },
            onCopySource = { opt ->
                onCopyOfflineScriptSource(opt)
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
        if (item.isImage) {
            val allInboxImages = remember(inboxItems) { inboxItems.filter { it.isImage } }
            InboxImageDetailSheet(
                item = item,
                allImages = allInboxImages.ifEmpty { listOf(item) },
                onLaunchVisionAi = { target ->
                    vm.inspectingClipItem = null
                    vm.pendingVisionAiRelayImages = listOf(target)
                },
                onCopyImage = { target ->
                    onCopyClipboardItem(target)
                },
                onSaveToGallery = { target ->
                    onSaveInboxImageToGallery(target)
                },
                onShareImage = { target ->
                    onShareInboxImage(target)
                },
                onDelete = { target ->
                    val currentIdx = allInboxImages.indexOfFirst { it.id == target.id }
                    val remaining = allInboxImages.filterNot { it.id == target.id }
                    PcClipboardStore.deleteItem(context, target.id)
                    vm.inspectingClipItem = if (remaining.isEmpty()) {
                        null
                    } else {
                        remaining[currentIdx.coerceIn(0, remaining.lastIndex)]
                    }
                    onShowToast("已删除图片记录", false)
                },
                onDismiss = { vm.inspectingClipItem = null }
            )
        } else {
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
    }

    vm.clinicalInboxPickerTarget?.let { intakeTarget ->
        val isSingleBlock = intakeTarget.targetKind == "block" && intakeTarget.blockId.isNotBlank()
        val supportsCombined = intakeTarget.targetKind == "admission_capture" ||
            isSingleBlock ||
            (intakeTarget.targetKind == "course_labs" && intakeTarget.courseGroupId.isNotBlank())
        ClinicalInboxQuickPickSheet(
            target = intakeTarget,
            inboxItems = inboxItems,
            stagedImages = vm.clinicalIntakeStagedImages,
            supportsCombinedAiAttach = supportsCombined,
            isSingleBlockTarget = isSingleBlock,
            onTakePhotoAdd = {
                onTakePhotoForClinicalIntake(intakeTarget)
            },
            onPickGalleryAdd = {
                onPickGalleryForClinicalIntake(intakeTarget)
            },
            onToggleInboxImage = { img ->
                vm.toggleStagedIntakeImage(img)
            },
            onRemoveStagedImage = { id ->
                vm.removeStagedIntakeImage(id)
            },
            onClearStagedImages = {
                vm.clinicalIntakeStagedImages = emptyList()
            },
            onAttachForCombinedAi = { chosenImgs ->
                when {
                    intakeTarget.targetKind == "admission_capture" -> {
                        vm.setAdmissionAttachments(intakeTarget.patientId, chosenImgs)
                        onShowToast("已挂载 ${chosenImgs.size} 张报告图，点 AI 拆块即可与口述文字一步发往手机 AI", true)
                    }
                    isSingleBlock -> {
                        vm.setBlockAttachments(intakeTarget.patientId, intakeTarget.blockId, chosenImgs)
                        onShowToast("已挂载 ${chosenImgs.size} 张照片，点下方 AI 按钮即可随本块上下文一步发往手机 AI", true)
                    }
                    intakeTarget.targetKind == "course_labs" && intakeTarget.courseGroupId.isNotBlank() -> {
                        vm.setDailyCourseAttachments(intakeTarget.courseGroupId, chosenImgs)
                        onShowToast("已挂载 ${chosenImgs.size} 张报告图，点 AI 拆块即可与口述文字一步发往手机 AI", true)
                    }
                }
                vm.clinicalIntakeStagedImages = emptyList()
                vm.clinicalInboxPickerTarget = null
            },
            onLaunchVisionForStagedImages = { chosenImgs ->
                vm.clinicalIntakeStagedImages = emptyList()
                vm.clinicalInboxPickerTarget = null
                vm.pendingVisionIntakeTarget = intakeTarget
                vm.pendingVisionAiRelayImages = chosenImgs
            },
            onAppendRawText = { rawTxt ->
                vm.clinicalIntakeStagedImages = emptyList()
                vm.clinicalInboxPickerTarget = null
                vm.applyVisionTextToClinicalDestination(
                    context = context,
                    destinationKind = intakeTarget.targetKind,
                    text = rawTxt,
                    preferredPatientId = intakeTarget.patientId,
                    preferredBlockId = intakeTarget.blockId
                )
            },
            onDismiss = {
                vm.clinicalIntakeStagedImages = emptyList()
                vm.clinicalInboxPickerTarget = null
            }
        )
    }

    vm.careLevelQuickSheetPatientId?.let { pid ->
        val targetPatient = patientState.patients.firstOrNull { it.id == pid }
        if (targetPatient == null) {
            vm.careLevelQuickSheetPatientId = null
        } else {
            PatientCareLevelQuickSheet(
                patient = targetPatient,
                onSave = { level, intervalDays, archived ->
                    PatientNotesStore.updatePatientCareAndArchive(
                        context = context,
                        patientId = targetPatient.id,
                        careLevel = level,
                        courseIntervalDays = intervalDays,
                        archived = archived
                    )
                    vm.careLevelQuickSheetPatientId = null
                    val label = if (archived) "已归档（停止日常病程提醒）" else "已设为「${level.label}」"
                    onShowToast(label, false)
                },
                onDismiss = { vm.careLevelQuickSheetPatientId = null }
            )
        }
    }

    vm.pendingVisionAiRelayImages?.let { images ->
        if (images.isEmpty()) {
            vm.pendingVisionAiRelayImages = null
            vm.pendingVisionIntakeTarget = null
        } else {
            VisionAiRelaySheet(
                initialImages = images,
                defaultClinicalPreset = !minimalMode || vm.pendingVisionIntakeTarget != null,
                targetLabel = vm.pendingVisionIntakeTarget?.label.orEmpty(),
                onAddFromCamera = onTakePhotoForVisionSheet,
                onAddFromGallery = onPickGalleryForVisionSheet,
                onRemoveImage = { id ->
                    vm.pendingVisionAiRelayImages = vm.pendingVisionAiRelayImages?.filterNot { it.id == id }
                },
                onDispatch = { chosen, app, prompt, copyOnly ->
                    vm.launchVisionAiRelay(
                        context = context,
                        imageItems = chosen,
                        app = app,
                        promptText = prompt,
                        copyOnly = copyOnly
                    )
                },
                onDismiss = {
                    vm.pendingVisionAiRelayImages = null
                    vm.pendingVisionIntakeTarget = null
                }
            )
        }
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
            onConfirm = { code, bed, note, deptId, diseaseId, careLevel, archived ->
                when (mode) {
                    is PatientMetaMode.Create -> {
                        val created = PatientNotesStore.createPatient(
                            context = context,
                            code = code,
                            bedNumber = bed,
                            note = note,
                            departmentId = deptId,
                            diseaseId = diseaseId,
                            allowBlankBed = true,
                            careLevel = careLevel
                        )
                        vm.patientMetaSheetMode = null
                        vm.selectedWorkspaceStage = RecordStage.ADMISSION
                        vm.expandedCourseGroupId = null
                        onShowToast("已新建「${created.displayTitle}」（${created.careLevelBadgeText}）", false)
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
                            diseaseId = diseaseId,
                            careLevel = careLevel,
                            archived = archived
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
            is PendingAiFillConfirm.GroupSingleBlockGenerate -> OrionConfirmDialog(
                title = "「${req.group.title}」已有手改正文",
                message = "当前已录入 ${req.targetBlock.content.length} 字，为防误覆盖，是否依据最新病历重新生成并替换？（支持一键撤销还原）",
                confirmLabel = "覆盖重生成",
                dangerConfirm = true,
                onConfirm = {
                    vm.pendingAiFillConfirm = null
                    vm.executeGroupSingleBlockAiGenerate(
                        context, req.patientId, req.deptDiseaseLabel, req.group, req.targetBlock,
                        forceExternalPicker = req.forceExternalPicker
                    )
                },
                onDismiss = { vm.pendingAiFillConfirm = null }
            )

            is PendingAiFillConfirm.BlockConflict -> OrionConfirmDialog(
                title = "「${req.blockTitle}」期间已被手改",
                message = "AI 处理期间检测到您修改了该分块（当前 ${req.manualContent.length} 字，AI 结果 ${req.aiResult.length} 字）。为防止丢失手改，请选择保留手改或采用 AI 结果（采用后仍可一键撤销）。",
                confirmLabel = "采用 AI 结果",
                dismissLabel = "保留手改",
                onConfirm = {
                    vm.pendingAiFillConfirm = null
                    vm.applyConflictAiBlockResult(context, req)
                },
                onDismiss = {
                    vm.pendingAiFillConfirm = null
                    onShowToast("已保留您的手改内容", false)
                }
            )

            is PendingAiFillConfirm.AdmissionParse,
            is PendingAiFillConfirm.FirstCourseGenerate -> {
                fun runBatch(overwrite: Boolean) {
                    vm.pendingAiFillConfirm = null
                    when (req) {
                        is PendingAiFillConfirm.AdmissionParse -> vm.executeAdmissionAiParse(
                            context, req.patientId, req.deptDiseaseLabel, req.rawCapture, req.templates,
                            overwriteExisting = overwrite, forceExternalPicker = req.forceExternalPicker,
                            attachedImages = req.attachedImages
                        )
                        is PendingAiFillConfirm.FirstCourseGenerate -> vm.executeFirstCourseAiGenerate(
                            context, req.patientId, req.deptDiseaseLabel, req.group, req.admissionSummary,
                            overwriteExisting = overwrite, forceExternalPicker = req.forceExternalPicker
                        )
                        else -> Unit
                    }
                }
                val (titleText, bodyText) = when (req) {
                    is PendingAiFillConfirm.AdmissionParse ->
                        "已有 ${req.filledCount} 个入院分块包含正文" to
                            "为避免覆盖您已手改的内容，可选择「仅填空白块」，或「覆盖全部重填」（支持增量一键撤销）。"
                    is PendingAiFillConfirm.FirstCourseGenerate ->
                        "首程已有 ${req.filledCount} 个核心分块包含正文" to
                            "可选择「仅填空白块」保护已有文字，或「覆盖全部重填」（优先对齐入院初步诊断、不改诊疗计划，支持增量一键撤销）。"
                    else -> "" to ""
                }
                OrionConfirmDialog(
                    title = titleText,
                    message = bodyText,
                    confirmLabel = "仅填空白块",
                    onConfirm = { runBatch(false) },
                    onDismiss = { vm.pendingAiFillConfirm = null },
                    secondaryLabel = "覆盖重填",
                    secondaryDanger = true,
                    onSecondary = { runBatch(true) }
                )
            }
        }
    }

    vm.pendingTemplateImportPreview?.let { preview ->
        val conflictList = preview.conflictingDeptNames.take(4).joinToString("、") +
            if (preview.conflictingDeptNames.size > 4) " 等 ${preview.conflictingDeptNames.size} 个科室" else ""
        OrionConfirmDialog(
            title = "导入模板与现有科室冲突",
            message = "待导入的 ${preview.departments.size} 个科室中，以下科室已存在：$conflictList。\n请选择「另存为副本」保留现有模板，或「覆盖同名科室」。",
            confirmLabel = "另存为副本",
            onConfirm = {
                vm.confirmTemplateImport(context, com.hidble.phonekeyboard.clinical.TemplateImportConflictPolicy.COPY_AS_NEW)
            },
            onDismiss = { vm.pendingTemplateImportPreview = null },
            secondaryLabel = "覆盖同名",
            secondaryDanger = true,
            onSecondary = {
                vm.confirmTemplateImport(context, com.hidble.phonekeyboard.clinical.TemplateImportConflictPolicy.OVERWRITE)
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
            minimalMode = minimalMode,
            activePatientTitle = activePatient?.displayTitle,
            onRefreshClipboard = {
                val clip = onReadClipboardText()
                vm.openExternalAiReturnFromClipboard(clip)
            },
            onConfirmApply = { editedPlain, overwriteOverride ->
                when (val t = preview.relay.target) {
                    is com.hidble.phonekeyboard.clinical.ExternalAiRelayTarget.AdmissionSplit ->
                        vm.setAdmissionAttachments(t.patientId, emptyList())
                    is com.hidble.phonekeyboard.clinical.ExternalAiRelayTarget.DailyCourseSplit ->
                        vm.setDailyCourseAttachments(t.groupId, emptyList())
                    else -> Unit
                }
                vm.applyExternalAiReturn(
                    context = context,
                    editedPlainText = editedPlain,
                    overwriteExistingOverride = overwriteOverride,
                    minimalMode = minimalMode
                )
            },
            onApplyVisionClinical = { destKind, editedPlain ->
                val vTarget = preview.relay.target as? com.hidble.phonekeyboard.clinical.ExternalAiRelayTarget.VisionExtract
                vm.applyVisionTextToClinicalDestination(
                    context = context,
                    destinationKind = destKind,
                    text = editedPlain,
                    preferredPatientId = vTarget?.preferredPatientId.orEmpty(),
                    preferredBlockId = vTarget?.preferredBlockId.orEmpty()
                )
            },
            onSendVisionTextToPc = { editedPlain ->
                val txt = editedPlain.trim()
                if (txt.isNotEmpty()) {
                    vm.cancelPendingExternalAiRelay()
                    onSendVisionTextToPc(txt)
                }
            },
            onSaveVisionTextAsBlock = if (!minimalMode) {
                { editedPlain ->
                    val txt = editedPlain.trim()
                    if (txt.isNotEmpty()) {
                        vm.cancelPendingExternalAiRelay()
                        onSaveSharedAsNewBlock(txt)
                    }
                }
            } else null,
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
            if (raw.isBlank()) "v4.14.0" else "v${raw.substringBefore('-')}"
        }
        DevlogDigestSheet(
            appVersionLabel = versionLabel,
            onDismiss = { vm.showDevlogDigestSheet = false }
        )
    }

    vm.pendingHookFallbackSend?.let { pending ->
        if (pending.detectedOs == "MAC") {
            OrionConfirmDialog(
                title = "未检测到 Mac 剪贴板助手",
                message = "当前将走兜底「钩子模式」发送；如果 Mac 上没有运行翻译钩子脚本，直接发送会打出乱码。\n\n推荐优先启动或部署更省心的「Mac 双向剪贴板助手」（免辅助功能权限、0.2 秒秒贴）。",
                confirmLabel = "部署剪贴板助手",
                secondaryLabel = "已开钩子，继续",
                dismissLabel = "取消",
                onConfirm = {
                    vm.pendingHookFallbackSend = null
                    vm.offlineDeployInitialOptionId = "mac"
                    vm.showOfflineDeploySheet = true
                },
                onSecondary = {
                    onConfirmHookFallbackSend(pending.rawText, pending.taskTitle, pending.sentTrackPatientId, pending.sentTrackBlockIds)
                },
                onDismiss = { vm.pendingHookFallbackSend = null }
            )
        } else {
            val osHint = if (pending.detectedOs == "WIN") {
                "当前 Windows 电脑未运行双向剪贴板助手；如果也没有开启翻译钩子脚本，直接发送会打出乱码。\n\n绝大多数 Windows 电脑直接切回「Windows · GBK」即可免脚本正常打字。"
            } else {
                "当前未检测到双向剪贴板助手；如果电脑上也没有开启翻译钩子脚本，直接发送会打出乱码。\n\n若当前为 Windows 电脑，建议一键切回「Windows · GBK」后再发送。"
            }
            OrionConfirmDialog(
                title = "当前处于兜底「钩子模式」",
                message = osHint,
                confirmLabel = "切回 GBK 并发送",
                secondaryLabel = "已开钩子，继续",
                dismissLabel = "取消",
                onConfirm = {
                    onSwitchToGbkAndSend(pending.rawText, pending.taskTitle, pending.sentTrackPatientId, pending.sentTrackBlockIds)
                },
                onSecondary = {
                    onConfirmHookFallbackSend(pending.rawText, pending.taskTitle, pending.sentTrackPatientId, pending.sentTrackBlockIds)
                },
                onDismiss = { vm.pendingHookFallbackSend = null }
            )
        }
    }

    if (vm.showStopOutputBackDialog) {
        OrionConfirmDialog(
            title = "正在向电脑输入中",
            message = "当前已输入 ${outputProgress.sent}/${outputProgress.total} ${outputProgress.unitLabel}，退出应用会中止传输。确定急停并退出？",
            confirmLabel = "急停并退出",
            dismissLabel = "继续输入",
            dangerConfirm = true,
            onConfirm = {
                vm.showStopOutputBackDialog = false
                vm.outputController.stopOutput("已急停并退出")
                onFinishActivity()
            },
            onDismiss = { vm.showStopOutputBackDialog = false }
        )
    }
}

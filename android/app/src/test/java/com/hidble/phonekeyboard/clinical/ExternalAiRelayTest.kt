package com.hidble.phonekeyboard.clinical

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExternalAiRelayTest {

    @Test
    fun executionModeAndExternalAppFallbackSafely() {
        assertEquals(AiExecutionMode.API, AiExecutionMode.fromId(null))
        assertEquals(AiExecutionMode.API, AiExecutionMode.fromId("unknown"))
        assertEquals(AiExecutionMode.EXTERNAL_APP, AiExecutionMode.fromId("external_app"))

        assertEquals(ExternalAiApp.CHATGPT, ExternalAiApp.fromId(null))
        assertEquals(ExternalAiApp.GEMINI, ExternalAiApp.fromId("gemini"))
        assertEquals(ExternalAiApp.DEEPSEEK, ExternalAiApp.fromId("deepseek"))
        assertEquals(ExternalAiApp.DOUBAO, ExternalAiApp.fromId("doubao"))
        assertEquals(ExternalAiApp.ASK_EVERY_TIME, ExternalAiApp.fromId("ask"))
        assertEquals(ExternalAiApp.SYSTEM_SHARE, ExternalAiApp.fromId("system_share"))
        assertEquals("com.openai.chatgpt", ExternalAiApp.CHATGPT.packageName)
        assertEquals("com.google.android.apps.bard", ExternalAiApp.GEMINI.packageName)
        assertEquals("com.deepseek.chat", ExternalAiApp.DEEPSEEK.packageName)
        assertEquals("com.larus.nova", ExternalAiApp.DOUBAO.packageName)
    }

    @Test
    fun configReadinessAllowsExternalRelayWithoutApiKey() {
        val relayConfig = AiPolishConfig(
            executionMode = AiExecutionMode.EXTERNAL_APP,
            externalAiApp = ExternalAiApp.GEMINI,
            apiKey = ""
        )
        assertFalse(relayConfig.isApiConfigured)
        assertTrue(relayConfig.isExternalRelayMode)
        assertTrue(relayConfig.isReadyForDefaultAction)

        val apiOnlyUnconfigured = AiPolishConfig(
            executionMode = AiExecutionMode.API,
            apiKey = ""
        )
        assertFalse(apiOnlyUnconfigured.isApiConfigured)
        assertFalse(apiOnlyUnconfigured.isReadyForDefaultAction)
    }

    @Test
    fun singleMessagePromptMergesSystemPromptAndTailGuard() {
        val plain = AiPromptPayload(
            systemPrompt = "你是一位严谨的内科住院医师。",
            userPrompt = "润色以下主诉：咳嗽3天",
            maxTokens = 256,
            expectJsonObject = false
        ).toExternalSingleMessage()

        assertTrue(plain.contains("【全局角色与书写要求】"))
        assertTrue(plain.contains("你是一位严谨的内科住院医师。"))
        assertTrue(plain.contains("润色以下主诉：咳嗽3天"))
        assertTrue(plain.contains("仅直接输出最终纯文本病历正文"))

        val jsonPrompt = AiPromptPayload(
            systemPrompt = "",
            userPrompt = "拆解入院病史",
            maxTokens = 2000,
            expectJsonObject = true
        ).toExternalSingleMessage()

        assertFalse(jsonPrompt.contains("【全局角色与书写要求】"))
        assertTrue(jsonPrompt.contains("仅输出单个合法 JSON 代码块"))
    }

    @Test
    fun cleanExternalPlainReplyStripsMarkdownAndThinkButKeepsClinicalBlanks() {
        val raw = """
            <think>先整理四维评估结构</think>
            ```markdown
            ### 一、诊断评估
            **初步诊断**：社区获得性肺炎。
            > 沟通时间：___年___月___日    预估费用约___元
            ```
        """.trimIndent()

        val cleaned = ExternalAiRelayHelper.cleanExternalPlainReply(raw)
        assertEquals(
            "一、诊断评估\n初步诊断：社区获得性肺炎。\n沟通时间：___年___月___日    预估费用约___元",
            cleaned
        )

        // 行首临床比较符号（>38.5℃、> 140/90 mmHg、>= 38℃）必须原样保留，绝不误判为 Markdown 引用
        val clinicalThresholds = ">38.5℃持续2天\n> 140/90 mmHg\n>= 0.04 ng/mL\n> 备注：复查血常规"
        assertEquals(
            ">38.5℃持续2天\n> 140/90 mmHg\n>= 0.04 ng/mL\n备注：复查血常规",
            ExternalAiRelayHelper.cleanExternalPlainReply(clinicalThresholds)
        )
    }

    @Test
    fun clipboardAutoDetectSkipsOwnPromptDismissedAndExpiredRelays() {
        val sentPrompt = "【任务】请润色：发热伴咳嗽3天。"
        val now = 1_700_000_000_000L
        val relay = PendingExternalAiRelay(
            id = "relay-1",
            createdAtMs = now,
            targetApp = ExternalAiApp.CHATGPT,
            targetAppLabel = "ChatGPT",
            sceneLabel = "病历块 · 主诉",
            promptText = sentPrompt,
            promptFingerprint = ExternalAiRelayHelper.computeTextFingerprint(sentPrompt),
            expectJsonBlocks = false,
            target = ExternalAiRelayTarget.QuickInput(backupText = "发热伴咳嗽3天")
        )

        // Normalized CRLF / trailing space of own prompt must still be rejected
        assertFalse(
            ExternalAiRelayHelper.shouldAutoPromptClipboardReply(
                relay = relay,
                clipboardText = "  $sentPrompt\r\n ",
                nowMs = now + 5_000L
            )
        )
        assertFalse(
            ExternalAiRelayHelper.shouldAutoPromptClipboardReply(
                relay = relay,
                clipboardText = "   ",
                nowMs = now + 5_000L
            )
        )

        val replyText = "发热、咳嗽3天。"
        assertTrue(
            ExternalAiRelayHelper.shouldAutoPromptClipboardReply(
                relay = relay,
                clipboardText = replyText,
                nowMs = now + 10_000L
            )
        )

        val dismissedRelay = relay.copy(
            dismissedClipFingerprint = ExternalAiRelayHelper.computeTextFingerprint(replyText)
        )
        assertFalse(
            ExternalAiRelayHelper.shouldAutoPromptClipboardReply(
                relay = dismissedRelay,
                clipboardText = replyText,
                nowMs = now + 15_000L
            )
        )
        assertNotEquals(relay.promptFingerprint, dismissedRelay.dismissedClipFingerprint)

        // Expired (>30 minutes) must not auto-pop
        assertFalse(
            ExternalAiRelayHelper.shouldAutoPromptClipboardReply(
                relay = relay,
                clipboardText = replyText,
                nowMs = now + ExternalAiRelayHelper.AUTO_DETECT_MAX_AGE_MS + 1_000L
            )
        )
    }

    @Test
    fun buildReturnPreviewParsesFirstCourseJsonAndLocksAdmissionPrelimDx() {
        val targets = listOf(
            CourseTargetBlock(SectionKeys.CASE_SUMMARY, "病例特点", ""),
            CourseTargetBlock(SectionKeys.PRELIM_DX, "初步诊断", ""),
            CourseTargetBlock(SectionKeys.DX_BASIS, "诊断依据", "")
        )
        val relay = PendingExternalAiRelay(
            targetApp = ExternalAiApp.GEMINI,
            targetAppLabel = "Gemini",
            sceneLabel = "首次病程生成（JSON 多块）",
            promptText = "prompt",
            promptFingerprint = ExternalAiRelayHelper.computeTextFingerprint("prompt"),
            expectJsonBlocks = true,
            target = ExternalAiRelayTarget.FirstCourseGenerate(
                patientId = "p1",
                groupId = "g1",
                groupTitle = "首次病程记录",
                targets = targets,
                fixedPrelimDx = "1. 社区获得性肺炎",
                overwriteExisting = true
            )
        )

        val messyGeminiReply = """
            好的，以下为您整理的首次病程 JSON：
            ```json
            {
              "case_summary": "### 病例特点\n**老年男性**，咳嗽发热3天。",
              "dx_basis": "1. 社区获得性肺炎：①发热咳嗽3天；②胸片示右下肺斑片影。"
            }
            ```
            希望有帮助！
        """.trimIndent()

        val preview = ExternalAiRelayHelper.buildReturnPreview(
            relay = relay,
            rawReply = messyGeminiReply,
            sourceLabel = "剪贴板"
        )
        assertEquals(3, preview.parsedBlockMap.size)
        assertEquals("病例特点\n老年男性，咳嗽发热3天。", preview.parsedBlockMap[SectionKeys.CASE_SUMMARY])
        assertEquals("1. 社区获得性肺炎", preview.parsedBlockMap[SectionKeys.PRELIM_DX])
        assertTrue(preview.parsedBlockMap[SectionKeys.DX_BASIS].orEmpty().contains("右下肺斑片影"))
    }

    @Test
    fun buildAdmissionSplitPromptSharesSameProtocolForExternalRelay() {
        val cfg = AiPolishConfig(executionMode = AiExecutionMode.EXTERNAL_APP)
        val targets = listOf(
            AdmissionTargetBlock(SectionKeys.CHIEF_COMPLAINT, "主诉", "", false),
            AdmissionTargetBlock(SectionKeys.HPI, "现病史", "", false)
        )
        val payload = AiPolishClient.buildAdmissionSplitPrompt(
            config = cfg,
            deptDiseaseLabel = "呼吸内科 · 肺炎",
            rawCapture = "患者男性65岁，咳嗽咳痰3天伴发热最高38.8℃。",
            targets = targets
        ).getOrThrow()

        assertTrue(payload.expectJsonObject)
        val singleMsg = payload.toExternalSingleMessage()
        assertTrue(singleMsg.contains("呼吸内科 · 肺炎"))
        assertTrue(singleMsg.contains("chief_complaint"))
        assertTrue(singleMsg.contains("仅输出单个合法 JSON 代码块"))
    }

    @Test
    fun cleanExternalPlainReplyUnwrapsSingleFencedBlockWithShortPreamble() {
        val raw = """
            好的，已为您润色如下：
            ```text
            主诉：反复咳嗽、咳痰3天，加重伴发热1天。
            ```
            供参考
        """.trimIndent()
        assertEquals(
            "主诉：反复咳嗽、咳痰3天，加重伴发热1天。",
            ExternalAiRelayHelper.cleanExternalPlainReply(raw)
        )
    }

    @Test
    fun persistenceRoundTripsAllFourTargetTypes() {
        val quick = PendingExternalAiRelay(
            id = "r-quick",
            createdAtMs = 1_700_000_000_000L,
            targetApp = ExternalAiApp.CHATGPT,
            targetAppLabel = "ChatGPT",
            sceneLabel = "快速润色",
            promptText = "prompt-q",
            promptFingerprint = ExternalAiRelayHelper.computeTextFingerprint("prompt-q"),
            expectJsonBlocks = false,
            target = ExternalAiRelayTarget.QuickInput(backupText = "原稿文本"),
            dismissedClipFingerprint = "dismissed-fp"
        )
        assertEquals(quick, ExternalAiRelayPersistence.deserialize(ExternalAiRelayPersistence.serialize(quick)))

        val single = quick.copy(
            id = "r-single",
            target = ExternalAiRelayTarget.SingleBlock(
                patientId = "p1",
                blockId = "b1",
                blockTitle = "现病史",
                startedUpdatedAtMs = 123456L,
                originalDraft = "草稿",
                batchScopeTag = "grp-1"
            )
        )
        assertEquals(single, ExternalAiRelayPersistence.deserialize(ExternalAiRelayPersistence.serialize(single)))

        val admission = quick.copy(
            id = "r-adm",
            expectJsonBlocks = true,
            attachedImageIds = listOf(501L, 502L),
            target = ExternalAiRelayTarget.AdmissionSplit(
                patientId = "p2",
                templates = listOf(
                    BlockTemplateNode(
                        id = "tpl-1",
                        title = "主诉",
                        stage = RecordStage.ADMISSION,
                        sectionKey = SectionKeys.CHIEF_COMPLAINT,
                        promptText = "20字以内",
                        prefillContent = false,
                        aiSceneMode = AiSceneModes.BLOCK_POLISH,
                        aiContextFlags = listOf(AiContextFlags.ADMISSION)
                    )
                ),
                targets = listOf(
                    AdmissionTargetBlock(
                        sectionKey = SectionKeys.CHIEF_COMPLAINT,
                        title = "主诉",
                        templateHint = "20字以内",
                        isTemplateStandardized = true
                    )
                ),
                overwriteExisting = false
            )
        )
        assertEquals(admission, ExternalAiRelayPersistence.deserialize(ExternalAiRelayPersistence.serialize(admission)))

        val firstCourse = quick.copy(
            id = "r-fc",
            expectJsonBlocks = true,
            target = ExternalAiRelayTarget.FirstCourseGenerate(
                patientId = "p3",
                groupId = "g3",
                groupTitle = "首次病程记录",
                targets = listOf(CourseTargetBlock(SectionKeys.CASE_SUMMARY, "病例特点", "概括病史")),
                fixedPrelimDx = "1. 社区获得性肺炎",
                overwriteExisting = true
            )
        )
        assertEquals(
            firstCourse,
            ExternalAiRelayPersistence.deserialize(ExternalAiRelayPersistence.serialize(firstCourse))
        )

        val dailyCourse = quick.copy(
            id = "r-daily",
            expectJsonBlocks = true,
            target = ExternalAiRelayTarget.DailyCourseSplit(
                patientId = "p4",
                groupId = "g4",
                groupTitle = "日常病程记录",
                targets = listOf(
                    CourseTargetBlock(SectionKeys.ROUND_SUBJ, "症状与体征", ""),
                    CourseTargetBlock(SectionKeys.ROUND_LABS, "辅助检查", ""),
                    CourseTargetBlock(SectionKeys.ROUND_PLAN, "病情分析与诊疗计划", "")
                ),
                overwriteExisting = true
            )
        )
        assertEquals(
            dailyCourse,
            ExternalAiRelayPersistence.deserialize(ExternalAiRelayPersistence.serialize(dailyCourse))
        )

        val vision = quick.copy(
            id = "r-vision",
            sceneLabel = "多图识图提取（3 张图）",
            expectJsonBlocks = false,
            target = ExternalAiRelayTarget.VisionExtract(
                imageCount = 3,
                imageIds = listOf(101L, 102L, 103L),
                preferredPatientId = "p4",
                preferredBlockId = "b_labs",
                preferredTargetKind = "course_labs",
                preferredTargetLabel = "日常病程记录 · 辅助检查"
            )
        )
        assertEquals(
            vision,
            ExternalAiRelayPersistence.deserialize(ExternalAiRelayPersistence.serialize(vision))
        )
    }
}

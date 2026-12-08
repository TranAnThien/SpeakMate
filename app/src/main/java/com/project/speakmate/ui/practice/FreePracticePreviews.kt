package com.project.speakmate.ui.practice

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.project.speakmate.domain.model.Scenario
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.ui.components.ContentFilterUiState
import com.project.speakmate.ui.practice.state.CatalogSyncBanner
import com.project.speakmate.ui.practice.state.ScenarioCatalogPresentation
import com.project.speakmate.ui.practice.state.ScenarioCatalogUiState
import com.project.speakmate.ui.practice.state.ScenarioItemUiState
import com.project.speakmate.ui.practice.state.ScenarioPreparationPresentation
import com.project.speakmate.ui.practice.state.ScenarioPreparationUiState
import com.project.speakmate.ui.theme.SpeakMateTheme
import com.project.speakmate.utils.AppConstant

private object FreePracticePreviewFixtures {
    val categories = listOf(
        ContentFilterUiState(AppConstant.PRACTICE_CATEGORY_ALL, "Tất cả"),
        ContentFilterUiState("Đời sống", "Đời sống"),
        ContentFilterUiState("Du lịch", "Du lịch"),
        ContentFilterUiState("Công việc", "Công việc")
    )

    val catalogItems = listOf(
        ScenarioItemUiState(
            id = "cafe",
            title = "Quán cà phê",
            categoryLabel = "Đời sống",
            description = "Gọi đồ uống, hỏi giá và thanh toán",
            suggestedLevel = SpeakingLevel.A2,
            estimatedDurationMinutes = 5
        ),
        ScenarioItemUiState(
            id = "hotel",
            title = "Khách sạn",
            categoryLabel = "Du lịch",
            description = "Nhận phòng, hỏi tiện ích và dịch vụ",
            suggestedLevel = SpeakingLevel.A2,
            estimatedDurationMinutes = 5
        ),
        ScenarioItemUiState(
            id = "office",
            title = "Văn phòng",
            categoryLabel = "Công việc",
            description = "Báo cáo tiến độ dự án với quản lý",
            suggestedLevel = SpeakingLevel.B1,
            estimatedDurationMinutes = 7
        )
    )

    val cafePrep = ScenarioPreparationUiState(
        presentation = ScenarioPreparationPresentation.SUCCESS,
        practiceId = "cafe",
        scenarioId = "scenario-cafe",
        category = "Đời sống",
        title = "Gọi món tại quán cà phê",
        context = "Bạn đang ở một quán cà phê và muốn gọi đồ uống theo sở thích. Nhân viên sẽ hỏi cỡ, đá và cách thanh toán.",
        aiRole = "nhân viên quán",
        preCallHint = "Nghĩ trước món bạn muốn gọi. Bạn có thể hỏi thêm thông tin hoặc yêu cầu điều chỉnh khi cần.",
        scenario = Scenario("scenario-cafe", "Gọi món tại quán cà phê", "", "Prompt"),
        suggestedLevel = SpeakingLevel.A2,
        estimatedDurationMinutes = 5
    )

    val hotelPrep = ScenarioPreparationUiState(
        presentation = ScenarioPreparationPresentation.SUCCESS,
        practiceId = "hotel",
        scenarioId = "scenario-hotel",
        category = "Du lịch",
        title = "Khách sạn",
        context = "Bạn nhận phòng ở khách sạn. Hãy hỏi giờ trả phòng và các tiện ích.",
        aiRole = "lễ tân",
        preCallHint = "Nghĩ trước loại phòng bạn muốn và một tiện ích bạn muốn hỏi.",
        scenario = Scenario("scenario-hotel", "Khách sạn", "", "Prompt"),
        suggestedLevel = SpeakingLevel.A2,
        estimatedDurationMinutes = 5
    )

    val officePrep = ScenarioPreparationUiState(
        presentation = ScenarioPreparationPresentation.SUCCESS,
        practiceId = "office",
        scenarioId = "scenario-office",
        category = "Công việc",
        title = "Văn phòng",
        context = "Bạn đang báo cáo tiến độ dự án. Hãy mô tả phần đã làm và thống nhất bước tiếp theo.",
        aiRole = "quản lý",
        preCallHint = "Nghĩ đến một phần việc đã xong và một vấn đề cần hỗ trợ.",
        scenario = Scenario("scenario-office", "Văn phòng", "", "Prompt"),
        suggestedLevel = SpeakingLevel.B1,
        estimatedDurationMinutes = 7
    )
}

@Preview(showBackground = true)
@Composable
private fun Preview07BCatalogPopulated() {
    SpeakMateTheme {
        ScenarioCatalogScreen(
            state = ScenarioCatalogUiState(
                presentation = ScenarioCatalogPresentation.POPULATED,
                categories = FreePracticePreviewFixtures.categories,
                selectedCategoryId = AppConstant.PRACTICE_CATEGORY_ALL,
                scenarios = FreePracticePreviewFixtures.catalogItems,
                banner = CatalogSyncBanner.NONE
            ),
            onSelectCategory = {},
            onSelectScenario = {},
            onRetry = {},
            onReturnToPath = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun Preview07BPrepCafe() {
    SpeakMateTheme {
        ScenarioPreparationScreen(
            state = FreePracticePreviewFixtures.cafePrep,
            onBack = {},
            onStartCall = {},
            onRetry = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun Preview07BPrepHotel() {
    SpeakMateTheme {
        ScenarioPreparationScreen(
            state = FreePracticePreviewFixtures.hotelPrep,
            onBack = {},
            onStartCall = {},
            onRetry = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun Preview07BPrepOffice() {
    SpeakMateTheme {
        ScenarioPreparationScreen(
            state = FreePracticePreviewFixtures.officePrep,
            onBack = {},
            onStartCall = {},
            onRetry = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun Preview07CVerifying() {
    SpeakMateTheme {
        ScenarioPreparationScreen(
            state = FreePracticePreviewFixtures.cafePrep.copy(isStarting = true),
            onBack = {},
            onStartCall = {},
            onRetry = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun Preview07CReloading() {
    SpeakMateTheme {
        ScenarioPreparationScreen(
            state = FreePracticePreviewFixtures.cafePrep.copy(isReloading = true),
            onBack = {},
            onStartCall = {},
            onRetry = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun Preview07CVerificationFailed() {
    SpeakMateTheme {
        ScenarioPreparationScreen(
            state = FreePracticePreviewFixtures.cafePrep.copy(hasRefreshError = true),
            onBack = {},
            onStartCall = {},
            onRetry = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun Preview07CRemoved() {
    SpeakMateTheme {
        ScenarioPreparationScreen(
            state = ScenarioPreparationUiState(
                presentation = ScenarioPreparationPresentation.REMOVED
            ),
            onBack = {},
            onStartCall = {},
            onRetry = {}
        )
    }
}

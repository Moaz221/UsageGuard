package com.example.usageguard.ui.screens.Home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.usageguard.ui.design.UgRadius
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.usageguard.R
import kotlinx.coroutines.launch


import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.usageguard.ui.dashboard.DashboardScreen
import com.example.usageguard.ui.dashboard.DashboardViewModel


// Model لبيانات الشاشات (زي ما كان عندك)
data class OnboardingPage(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val lottieRawRes: Int = 0
)

@Composable
fun HomeScreen(
    showOnboarding: Boolean,
    onFinished: () -> Unit,
    openSettings: Boolean = false,
    // Modifier تم إضافته عشان تكون الـ Composable قابلة لإعادة الاستخدام بسهولة
    modifier: Modifier = Modifier
) {
    if (showOnboarding) {
        val pages = listOf(
            OnboardingPage(
                stringResource(R.string.onboarding_title_0),
                stringResource(R.string.onboarding_desc_0),
                Icons.Outlined.Insights,
                R.raw.limit_animation
            ),
            OnboardingPage(
                stringResource(R.string.onboarding_title_1),
                stringResource(R.string.onboarding_desc_1),
                Icons.Outlined.QueryStats,
                R.raw.wifigard
            ),
            OnboardingPage(
                stringResource(R.string.onboarding_title_2),
                stringResource(R.string.onboarding_desc_2),
                Icons.Outlined.Speed,
                R.raw.loading
            ),
            OnboardingPage(
                stringResource(R.string.onboarding_title_3),
                stringResource(R.string.onboarding_desc_3),
                Icons.Outlined.Shield,
                R.raw.vpn_animation
            )
        )

        val pagerState = rememberPagerState(pageCount = { pages.size })
        val scope = rememberCoroutineScope()

        Scaffold(
            containerColor = Color(0xFF121212),
            modifier = modifier // استخدم الـ Modifier هنا
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f)
                ) { index ->
                    OnboardingPageContent(page = pages[index])
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        Modifier.height(50.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        repeat(pages.size) { iteration ->
                            val color =
                                if (pagerState.currentPage == iteration) Color(0xFFD4A017) else Color(0xFF3A3A44)
                            Box(
                                modifier = Modifier
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .size(10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            if (pagerState.currentPage < pages.size - 1) {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            } else {
                                onFinished()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4A017)),
                        shape = RoundedCornerShape(UgRadius.card)
                    ) {
                        Text(
                            text = if (pagerState.currentPage == pages.size - 1) stringResource(R.string.btn_get_started) else stringResource(R.string.btn_next),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF12121A)
                        )
                    }
                }
            }
        }
    } else {
        // ⭐ هنا التغيير: بننادي على الـ DashboardScreen من الفولدر الجديد
        val dashboardViewModel: DashboardViewModel = viewModel()
        DashboardScreen(
            viewModel = dashboardViewModel,
            initialNavIndex = if (openSettings) 3 else 0
        )
    }
}

// ⭐ Composable اللي كان عندك باسم ActualDashboardContent مش محتاجه هنا.
// هيتم استبداله بالكامل بـ DashboardScreen
// @Composable
// fun ActualDashboardContent() {
//     Box(modifier = Modifier.fillMaxSize().background(Color(0xFF121212)), contentAlignment = Alignment.Center) {
//         Text(text = stringResource(R.string.dashboard_welcome), color = Color.White, fontSize = 20.sp)
//     }
// }

@Composable
fun OnboardingPageContent(page: OnboardingPage) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // أنيميشن Lottie بلون ذهبي على خلفية غامقة (نفس هوية التطبيق)
        if (page.lottieRawRes != 0) {
            val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(page.lottieRawRes))
            LottieAnimation(
                composition = composition,
                iterations = LottieConstants.IterateForever,
                modifier = Modifier
                    .size(280.dp)
                    .padding(bottom = 24.dp)
            )
        } else {
            Icon(
                imageVector = page.icon,
                contentDescription = null,
                tint = Color(0xFFD4A017),
                modifier = Modifier
                    .size(180.dp)
                    .padding(bottom = 32.dp)
            )
        }

        Text(
            text = page.title,
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = page.description,
            color = Color.LightGray,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}
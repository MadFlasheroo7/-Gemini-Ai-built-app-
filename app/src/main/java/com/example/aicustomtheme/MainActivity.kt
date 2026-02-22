package com.example.aicustomtheme

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aicustomtheme.ui.theme.AICustomThemeTheme

//class MainActivity : ComponentActivity() {
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//        enableEdgeToEdge()
//        setContent {
//            AICustomThemeTheme {
//                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
//                    Greeting(
//                        name = "Android",
//                        modifier = Modifier.padding(innerPadding)
//                    )
//                }
//            }
//        }
//    }
//}

class MainActivity : ComponentActivity() {

    // Obtain ViewModel via Manual DI
    private val viewModel: AppViewModel by viewModels {
        val appContainer = (application as Application).container
        AppViewModel.provideFactory(appContainer.backgroundRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            CustomTheme {
                val background by viewModel.backgroundState.collectAsStateWithLifecycle()

                AnimatedRootBackground(targetBackground = background) {
                    MainScreenContent(
                        onChangeToSolid = {
                            viewModel.setBackground(
                                AppBackground.SolidColor(
                                    0xFF000000
                                )
                            )
                        },
                        onChangeToGradient = {
                            viewModel.setBackground(
                                AppBackground.Gradient(
                                    0xFF220033,
                                    0xFF003322
                                )
                            )
                        },
                        onChangeToShader = { viewModel.setBackground(AppBackground.ShaderCanvas) }
                    )
                }
            }
        }
    }
}

@Composable
fun MainScreenContent(
    onChangeToSolid: () -> Unit,
    onChangeToGradient: () -> Unit,
    onChangeToShader: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CustomSurface(
            modifier = Modifier.padding(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CustomText(text = "Dynamic Root Background")

                CustomButton(text = "Solid Black", onClick = onChangeToSolid)
                CustomButton(text = "Custom Gradient", onClick = onChangeToGradient)
                CustomButton(text = "AGSL Shader", onClick = onChangeToShader)
            }
        }
    }
}
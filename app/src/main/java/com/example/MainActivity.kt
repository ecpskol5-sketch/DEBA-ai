package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.example.ai.LiveSessionViewModel
import com.example.ai.LiveSessionViewModelFactory
import com.example.ui.DebaMainScreen
import com.example.ui.theme.DebaAITheme

class MainActivity : ComponentActivity() {

    private val viewModel: LiveSessionViewModel by viewModels {
        LiveSessionViewModelFactory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DebaAITheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    DebaMainScreen(
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

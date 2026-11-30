package com.example.gifapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gifapp.ui.GifScreen
import com.example.gifapp.ui.GifViewModel
import com.example.gifapp.ui.theme.GifAppTheme

/** Единственный экран-контейнер. Вся картинка рисуется на Compose в GifScreen. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GifAppTheme {
                // ViewModel переживает поворот экрана — данные не пропадают
                val viewModel: GifViewModel = viewModel(factory = GifViewModel.Factory)
                GifScreen(viewModel)
            }
        }
    }
}

package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.screens.MainAppScreen
import com.example.viewmodel.EkotaViewModel

class MainActivity : ComponentActivity() {
  private lateinit var viewModel: EkotaViewModel

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    
    // Initialize the ViewModel so both onCreate and onNewIntent can access it
    viewModel = androidx.lifecycle.ViewModelProvider(this)[EkotaViewModel::class.java]
    
    // Process deep link if launched via link
    intent?.dataString?.let {
      viewModel.handleDeepLink(it)
    }

    setContent {
      MyApplicationTheme {
        MainAppScreen(
          viewModel = viewModel,
          modifier = Modifier.fillMaxSize()
        )
      }
    }
  }

  override fun onNewIntent(intent: android.content.Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    intent.dataString?.let {
      viewModel.handleDeepLink(it)
    }
  }
}


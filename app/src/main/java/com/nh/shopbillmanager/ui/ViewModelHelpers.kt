package com.nh.shopbillmanager.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nh.shopbillmanager.AppContainer
import com.nh.shopbillmanager.ShopBillApp

@Composable
fun appContainer(): AppContainer {
    val app = LocalContext.current.applicationContext as ShopBillApp
    return app.container
}

@Composable
inline fun <reified VM : ViewModel> shopViewModel(
    crossinline creator: (AppContainer) -> VM
): VM {
    val container = appContainer()
    return viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return creator(container) as T
            }
        }
    )
}

package com.example.clusterinfo.di

import com.example.clusterinfo.data.CarServiceConnection
import com.example.clusterinfo.data.LiveVehicleRepository
import com.example.clusterinfo.presentation.ClusterViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {

    factory {
        CarServiceConnection(
            context = androidContext()
        )
    }

    single {
        LiveVehicleRepository()
    }

    viewModel {
        ClusterViewModel(get(), get(), get())
    }
}
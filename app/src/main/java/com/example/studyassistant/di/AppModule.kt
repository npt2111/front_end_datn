package com.example.studyassistant.di

import org.koin.dsl.module

val appModule = module{

    // Database
//    single { AppDatabase.getDatabase(androidContext()) }
//    single { get<AppDatabase>().scoreDao() }
//
//    // Repository
//    single { ScoreRepository(get()) }
//
//    // Domain
//    single { GameEngine() }
//    single { SoundManager(androidContext()) }

    // ViewModel
    factory {
//        GameViewModel(
//            repository = get(),
//            engine = get(),
//            soundManager = get()
//        )
    }

}
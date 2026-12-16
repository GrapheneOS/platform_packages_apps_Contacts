package com.android.contacts.di.core

import javax.inject.Qualifier

@Retention(AnnotationRetention.BINARY)
@Qualifier
annotation class DefaultDispatcher

@Retention(AnnotationRetention.BINARY)
@Qualifier
annotation class IoDispatcher

@Retention(AnnotationRetention.BINARY)
@Qualifier
annotation class MainDispatcher

@Retention(AnnotationRetention.BINARY)
@Qualifier
annotation class MainImmediateDispatcher

@Retention(AnnotationRetention.BINARY)
@Qualifier
annotation class SimReadDispatcher

@Retention(AnnotationRetention.BINARY)
@Qualifier
annotation class DirectoryQueryDispatcher

@Retention(AnnotationRetention.BINARY)
@Qualifier
annotation class CacheDir

@Retention(AnnotationRetention.BINARY)
@Qualifier
annotation class PackagePreferences

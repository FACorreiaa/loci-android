package com.fernandocorreia.loci.core.domain

import javax.inject.Qualifier

/** The coroutine scope that lives as long as the process, for work a closing screen must not cancel. */
@Qualifier @Retention(AnnotationRetention.BINARY) public annotation class ApplicationScope

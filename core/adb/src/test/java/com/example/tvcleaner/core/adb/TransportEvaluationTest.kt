package com.example.tvcleaner.core.adb

import org.junit.Test
import java.io.File
import java.lang.reflect.Method
import java.lang.reflect.Modifier

class TransportEvaluationTest {
    @Test
    fun inspectDadb() {
        val clazz = Class.forName("dadb.Dadb")
        println("=== dadb.Dadb Methods ===")
        clazz.methods.forEach {
            println("${it.name}(${it.parameterTypes.joinToString { p -> p.simpleName }}): ${it.returnType.simpleName}")
        }

        val kpClazz = Class.forName("dadb.AdbKeyPair")
        println("=== dadb.AdbKeyPair Methods ===")
        kpClazz.methods.filter { Modifier.isStatic(it.modifiers) }.forEach {
            println("STATIC ${it.name}(${it.parameterTypes.joinToString { p -> p.simpleName }}): ${it.returnType.simpleName}")
        }
    }
}

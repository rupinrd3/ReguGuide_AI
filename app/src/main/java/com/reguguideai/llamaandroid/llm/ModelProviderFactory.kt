package com.reguchatai.llamaandroid.llm

import android.content.Context
import com.reguchatai.llamaandroid.llm.model.ModelProvider
import com.reguchatai.llamaandroid.llm.model.BuildType

class ModelProviderFactory(private val context: Context) {
    fun createProvider(buildType: BuildType): ModelProvider {
        when (buildType) {
            BuildType.DEBUG -> return AssetPackProvider(context)
            BuildType.RELEASE -> return ProdModelProvider(context)
        }
    }
}
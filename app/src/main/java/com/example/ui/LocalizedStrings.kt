package com.example.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.data.AppLanguage

@Composable
fun biString(
    language: AppLanguage,
    @StringRes bnRes: Int,
    @StringRes enRes: Int
): String = stringResource(id = if (language == AppLanguage.BANGLA) bnRes else enRes)

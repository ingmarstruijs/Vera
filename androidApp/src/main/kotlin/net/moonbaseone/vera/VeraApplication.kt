package net.moonbaseone.vera

import android.app.Application
import net.moonbaseone.vera.audio.AndroidAppointmentAudioPlayer
import net.moonbaseone.vera.audio.AndroidAppointmentAudioRecorder
import net.moonbaseone.vera.shared.di.initKoin
import net.moonbaseone.vera.shared.i18n.AndroidLocalePreferenceStore
import net.moonbaseone.vera.shared.i18n.LocaleController
import net.moonbaseone.vera.shared.i18n.LocalePreferenceStore
import net.moonbaseone.vera.shared.theme.AndroidThemePreferenceStore
import net.moonbaseone.vera.shared.theme.ThemeController
import net.moonbaseone.vera.shared.theme.ThemePreferenceStore
import net.moonbaseone.vera.shared.pocket.AppointmentAudioPlayer
import net.moonbaseone.vera.shared.pocket.AppointmentAudioRecorder
import net.moonbaseone.vera.shared.models.SpeechModelStore
import net.moonbaseone.vera.shared.speech.SherpaSpeechToText
import net.moonbaseone.vera.shared.speech.SherpaTextToSpeech
import net.moonbaseone.vera.shared.speech.SpeechToText
import net.moonbaseone.vera.shared.speech.TextToSpeech
import net.moonbaseone.vera.shared.translation.BergamotOnDeviceTranslator
import net.moonbaseone.vera.shared.translation.OnDeviceTranslator
import net.moonbaseone.vera.shared.vault.AndroidSecureKeyStore
import net.moonbaseone.vera.shared.vault.MedicalRecordStore
import net.moonbaseone.vera.shared.vault.SecureKeyStore
import net.moonbaseone.vera.shared.vault.SqlDelightMedicalRecordStore
import net.moonbaseone.vera.shared.vault.createAndroidVeraDatabase
import org.koin.android.ext.android.getKoin
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

class VeraApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidContext(this@VeraApplication)
            allowOverride(true)
            modules(
                module {
                    single<SecureKeyStore> { AndroidSecureKeyStore(get()) }
                    single<MedicalRecordStore> {
                        SqlDelightMedicalRecordStore(createAndroidVeraDatabase(get()))
                    }
                    single { SpeechModelStore(get()) }
                    single<SpeechToText> { SherpaSpeechToText(get()) }
                    single<TextToSpeech> { SherpaTextToSpeech(get()) }
                    single<OnDeviceTranslator> { BergamotOnDeviceTranslator(get()) }
                    single<AppointmentAudioRecorder> { AndroidAppointmentAudioRecorder(get()) }
                    single<AppointmentAudioPlayer> { AndroidAppointmentAudioPlayer() }
                    single<LocalePreferenceStore> { AndroidLocalePreferenceStore(get()) }
                    single<ThemePreferenceStore> { AndroidThemePreferenceStore(get()) }
                },
            )
        }
        getKoin().get<LocaleController>().bootstrap()
        getKoin().get<ThemeController>().bootstrap()
    }
}

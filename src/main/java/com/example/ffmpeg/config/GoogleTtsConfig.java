package com.example.ffmpeg.config;

import com.google.api.gax.core.CredentialsProvider;
import com.google.api.gax.core.FixedCredentialsProvider;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.auth.oauth2.ServiceAccountCredentials;
import com.google.cloud.speech.v1.SpeechClient;
import com.google.cloud.speech.v1.SpeechSettings;
import com.google.cloud.texttospeech.v1.TextToSpeechClient;
import com.google.cloud.texttospeech.v1.TextToSpeechSettings;
import com.google.cloud.translate.Translate;
import com.google.cloud.translate.TranslateOptions;
import com.google.cloud.translate.v3.TranslationServiceClient;
import com.google.cloud.translate.v3.TranslationServiceSettings;
import com.google.cloud.vision.v1.ImageAnnotatorClient;
import com.google.cloud.vision.v1.ImageAnnotatorSettings;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.FileInputStream;
import java.io.IOException;

@Configuration
public class GoogleTtsConfig{
  private final String credentials;
  private TextToSpeechSettings textToSpeechSettings;
  private SpeechSettings speechSettings;
  private TranslationServiceSettings translationServiceSettings;
  private ImageAnnotatorSettings imageAnnotatorSettings;

  public GoogleTtsConfig(@Value("${google.credentials.path}") String credentials) {
    this.credentials = credentials;
  }

  @PostConstruct
  public void init() throws IOException {
    FileInputStream serviceAccountStream = new FileInputStream(credentials);
    GoogleCredentials credentials = ServiceAccountCredentials.fromStream(serviceAccountStream);
    CredentialsProvider credentialsProvider = FixedCredentialsProvider.create(credentials);
    textToSpeechSettings =
        TextToSpeechSettings.newBuilder().setCredentialsProvider(credentialsProvider).build();
    speechSettings = SpeechSettings.newBuilder()
            .setCredentialsProvider(credentialsProvider)
            .build();

    translationServiceSettings = TranslationServiceSettings.newBuilder()
            .setCredentialsProvider(credentialsProvider)
            .build();

    imageAnnotatorSettings = ImageAnnotatorSettings.newBuilder()
            .setCredentialsProvider(credentialsProvider)
            .build();
  }

  @Bean
  public TextToSpeechClient textToSpeechClient() throws IOException {
    return TextToSpeechClient.create(textToSpeechSettings);
  }

  @Bean
  public SpeechClient speechClient() throws IOException {
    return SpeechClient.create(speechSettings);
  }

  @Bean
  public TranslationServiceClient translationServiceClient() throws IOException {
    return TranslationServiceClient.create(translationServiceSettings);
  }

  @Bean
  public Translate translate() {
    return TranslateOptions.getDefaultInstance().getService();
  }

  @Bean
  public ImageAnnotatorClient imageAnnotatorClient() throws IOException {
    return ImageAnnotatorClient.create(imageAnnotatorSettings);
  }

}

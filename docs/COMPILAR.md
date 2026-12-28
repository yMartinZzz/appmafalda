# Compilar

Requer JDK 17 ou mais novo e o SDK do Android 36 (o Android Studio instala os dois).

```bash
./gradlew testDebugUnitTest   # testes; as telas são desenhadas em app/build/telas
```

```bash
./gradlew assembleRelease     # app/build/outputs/apk/release/app-release.apk
```

## Assinatura

O Android só atualiza o app por cima se o APK novo tiver a **mesma chave** do anterior. Com outra chave é preciso desinstalar, e isso **apaga o progresso e as fotos**. Guarde os dois arquivos abaixo num lugar seguro, fora do repositório, e copie-os para a raiz do projeto na hora de compilar:

- `mafalda.jks`
- `assinatura.properties`, com as linhas `arquivo=mafalda.jks`, `senha=…` e `apelido=mafalda`

A cada versão nova, aumente `versionCode` em `app/build.gradle.kts`.

## Conteúdo

- Palavras e pistas: `conteudo/Vocabulario.kt` (uma linha por palavra; depois rode `tools/gerar_recursos.py`)
- Ordem dos treinos, frases, conversas e ditados: `conteudo/Trilha.kt`
- Quadro "Quero falar": `conteudo/Quadro.kt`

Não mude o `id` de uma palavra ou treino que ela já fez: é ele que liga ao progresso guardado.

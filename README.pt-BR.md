# Olauncher_Enzo

[English](README.md) | **Português (Brasil)**

O Olauncher_Enzo é um launcher minimalista para Android que ajuda você a usar menos o celular. A tela inicial é só texto: sem ícones, sem anúncios e sem acesso à internet. Ele mostra quanto tempo você passa em cada app e permite definir um limite diário para os que tomam tempo demais.

> **Versão modificada e não oficial do [Olauncher](https://github.com/tanujnotes/Olauncher)**, de [tanujnotes](https://github.com/tanujnotes). É baseada na v6.11.5, com modificações minhas desde novembro de 2026, e não tem vínculo com o autor original. Para o app oficial, acesse o repositório original.

<img src="docs/screenshots/home.jpg" alt="Tela inicial com o tempo de uso de cada app e o tempo de tela em vermelho, acima da meta de 3 horas" width="280">

## O que eu adicionei

- **Limite diário por app.** Escolha de 15 minutos a 2 horas por dia para cada app.
- **Avisos antes de o tempo acabar.** Uma notificação quando faltam 10 minutos e outra quando o tempo acaba.
- **Uma pausa em vez de um bloqueio total.** Com o tempo esgotado, abrir o app pelo launcher mostra uma tela de limite. Volte ou espere 10 segundos para ganhar mais 5 minutos.
- **Tempo de uso ao lado de cada app.** O tempo do dia aparece junto ao nome dos apps, na tela inicial e na lista de apps.
- **Meta diária de tempo de tela.** Defina uma meta de 1 a 6 horas. O tempo de tela na tela inicial fica vermelho quando você chega nela.
- **Papel de parede liso.** Preto ou branco, conforme o tema, gerado no próprio celular.

## O que eu removi

- A permissão de internet, mesmo que uma biblioteca a peça.
- O download diário de papel de parede, os links promocionais e o bloqueio de tela por administrador do dispositivo.
- O backup em nuvem e a transferência dos dados do app para outro aparelho.

## Instalação

Ainda não há um download pronto, então é preciso [compilar o app](#desenvolvimento). Ele funciona no Android 7.0 ou mais novo. O tempo de tela, o limite de apps e a meta diária precisam do Android 10 ou mais novo.

Depois de instalar, abra o app e escolha **Definir como launcher padrão** nas configurações dele.

## Como usar

- **Abrir a lista de apps:** deslize para cima na tela inicial.
- **Abrir as configurações:** toque e segure uma área vazia da tela inicial.

### Limitar um app

Nas configurações, toque no valor ao lado de **Limite de apps**. Na primeira vez, o Android pede que você permita o acesso ao uso. Depois, escolha **+ adicionar app**, selecione o app e defina o tempo diário. Toque em um limite para mudá-lo ou segure para removê-lo.

### Definir uma meta diária

Nas configurações, toque no valor ao lado de **Meta diária** e escolha a quantidade de horas. A meta é só um lembrete e nunca bloqueia nada.

## Como funciona o limite de apps

Nenhum serviço fica rodando em segundo plano. Quando você abre um app com limite, o launcher lê o registro de uso do Android e decide se abre, avisa ou mostra a tela de limite. Se o app abrir, um alarme é marcado para o próximo aviso. Quando ele toca, o launcher lê o uso real de novo antes de notificar.

**Limitação conhecida:** a tela de limite só aparece para apps abertos pelo launcher. Apps abertos por uma notificação ou pela tela de apps recentes não passam por ela.

## Privacidade

O app não tem permissão de internet, então não consegue enviar seus dados para lugar nenhum. O histórico de uso é lido no celular e nunca sai dele. O link do projeto original, nas configurações, abre no seu navegador.

## Desenvolvimento

Você precisa do JDK 17 e do Android SDK 36.

```bash
git clone https://github.com/EnzoEmir/Olauncher_Enzo.git
cd Olauncher_Enzo
chmod +x gradlew              # só no Linux e no macOS
./gradlew assembleDebug       # gera o APK de debug
./gradlew testDebugUnitTest   # roda os testes
```

O app é escrito em Kotlin com Android Views, View Binding, ViewModel, LiveData, Navigation e Coroutines.

- [`AppLimits.kt`](app/src/main/java/app/olauncher/data/AppLimits.kt) tem as regras do limite, separadas das APIs do Android e cobertas por [testes unitários](app/src/test/java/app/olauncher/data/AppLimitsTest.kt).
- [`AppLimitAlarms.kt`](app/src/main/java/app/olauncher/helper/AppLimitAlarms.kt) tem os alarmes e as notificações.
- [`build-apk.yml`](.github/workflows/build-apk.yml) compila e assina o APK com o GitHub Actions a cada push na `main`. A chave de assinatura fica nos secrets do repositório, nunca no código.

## Licença e créditos

O Olauncher_Enzo está disponível sob a [GNU GPLv3](LICENSE), a mesma licença do projeto original.

- **Projeto original:** [Olauncher](https://github.com/tanujnotes/Olauncher), de [tanujnotes](https://github.com/tanujnotes) e colaboradores.
- **Modificações desta versão:** [EnzoEmir](https://github.com/EnzoEmir).

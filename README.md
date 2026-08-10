# Monitor Tesouro Prefixado 2032 — Android

Projeto Android nativo em Kotlin/Jetpack Compose.

## O que está incluído
- Tela para acompanhar o Tesouro Prefixado 2032.
- Faixas: 14,60%, 14,70%, 14,80%, 14,90% e 15,00%.
- Lógica de alerta por limiar: se a taxa passar de 14,69% para 14,73%, dispara 14,70%.
- Cada faixa dispara uma única vez por dia.
- Gráfico intradiário.
- Máxima e mínima do dia.
- Tendência simples baseada nas últimas leituras.
- Atualização manual.
- Serviço em primeiro plano opcional para tentar consultar a cada 10 minutos durante 09:30–18:00.
- Notificações locais com som.

## Importante sobre a fonte de dados
Este projeto usa uma camada `TesouroRepository` separada da interface. O Android pode ter restrições de rede/execução em segundo plano e o endpoint do Tesouro Direto pode mudar. Antes de distribuir/publicar o APK, valide o endpoint oficial atual e as políticas de uso.

## Como abrir
1. Instale Android Studio.
2. Abra esta pasta como projeto.
3. Aguarde o Gradle sincronizar.
4. Conecte um aparelho Android ou use um emulador.
5. Execute o app.

## Permissões
O app solicita:
- INTERNET
- POST_NOTIFICATIONS (Android 13+)
- FOREGROUND_SERVICE
- FOREGROUND_SERVICE_DATA_SYNC

Em Android 13+, conceda a permissão de notificações quando solicitada.

## Sobre a atualização a cada 10 minutos
O serviço em primeiro plano é usado porque o Android não garante execução periódica exata de 10 minutos com WorkManager. Mesmo assim, o Android pode restringir processos em segundo plano, e o fabricante do aparelho pode aplicar economia de bateria. Para maior confiabilidade, uma futura versão pode usar um servidor + push FCM, eliminando a dependência do app estar executando no telefone.


## Calendário de atualização

- **Horário:** 09:30–18:00, horário de Brasília.
- **Dias:** segunda a sexta-feira.
- **Sem atualização:** sábados, domingos e dias sem cotação cadastrados no calendário do app.
- Para **2026**, o código inclui feriados nacionais de data fixa e os dias de Carnaval, Sexta-feira Santa e Corpus Christi definidos no calendário interno do monitor.
- Fora dessa janela, o serviço permanece ativo, mas não faz consultas.
- Às 18:00, as consultas do dia terminam; a próxima janela é no próximo dia de cotação.

Se houver mudança excepcional no calendário de negociação do Tesouro/B3, a lista de dias sem cotação precisa ser atualizada.

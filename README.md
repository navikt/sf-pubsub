# sf-pubsub [<img align="right" src="https://github.githubassets.com/images/modules/logos_page/GitHub-Mark.png" width="18" alt="GitHub repository" />](https://github.com/navikt/sf-pubsub)

![Grafana](https://img.shields.io/badge/Grafana-Dashboard-2ea043?logo=grafana&logoColor=white)

Integrasjonsapp for å speile data fra Salesforce Platform Events og Change Data Capture Events til systemer som Kafka, Prometheus, Kibana osv. via Pub/Sub API.

Eksempel på oppsett for å lytte til Salesforce Topic og publisere på Aiven Kafka:

1. Sørg for at Pub/Sub-integrasjonen har de nødvendige tillatelsene for å lese Salesforce Topic.
   Du må ha credentials satt opp i ditt namespace på NAIS. Spør #platform hvis dette er den første appen i namespace ditt.

2. Finn navnet på Salesforce Topic. Eksempler:
   - Change Data Capture event for et custom object `Something` blir `/data/Something__ChangeEvent`
   - Change Data Capture event for et native object `Task` blir `/data/TaskChangeEvent`
   - Et custom Platform event `BjornMessage__c` blir `/event/BjornMessage__e`

3. Hvis du skal publisere til en Kafka på Aiven, lag en topic yaml-fil under [./topic](https://github.com/navikt/sf-pubsub/tree/main/.topic).
   Navnekonvensjon og mappestruktur er `./topic/<namespace>/<dev/prod>/<topic-navn>.yaml`. Denne vil publiseres ved push til repoet.
   For forhåndsprovisjonering kan du også kjøre:
   ```shell
   kubectl apply -f <topic-yaml-fil> --context <dev-gcp/prod-gcp> -n <namespace>
    ```

4. Opprett `.nais/<namespace>/<app>/` for appen som lytter på Salesforce Topic, for eksempel `.nais/platforce/sf-pubsub-application-event/` eller `.nais/teamnks/sf-pubsub-etask/`. Appnavnet har prefikset `sf-pubsub-` etterfulgt av entitetsnavnet. Legg inn `dev-gcp.yaml` og `prod-gcp.yaml` med konfigurasjon for hvert miljø. `mergeYamlTask` merger filene med `.nais/default/<miljø>.yaml` og skriver resultatet til `.nais/<namespace>/<app>/target/<miljø>.yaml`. Namespace-mappen bestemmer `metadata.namespace` og `metadata.labels.team`. Hvis appfilen angir disse feltene, må de samsvare med mappen. Du trenger bare konfigurasjon som er spesifikk for appen. Eksempel:

 ```yaml
spec:
   ingresses:
      - "https://sf-pubsub-bjornmessage.intern.dev.nav.no"  # For å visuelt se whitelist-effekten i browser under /gui
   env:
      - name: WHITELIST_FILE
        value: '/whitelist/bjorn-message/dev.json'  # Bruk whitelist for å redusere event før videresending
      - name: KAFKA_TOPIC
        value: 'teamcrm.bjorn-message'  # Fullt navn på Kafka-topic: <namespace>.<topic-name>
      - name: SALESFORCE_TOPIC
        value: '/event/BjornMessage__e'  # Navn på Salesforce Topic
 ```

5. Oppdater [Bootstrap.kt](https://github.com/navikt/sf-pubsub/blob/main/src/main/kotlin/no/nav/sf/pubsub/Bootstrap.kt) med din app for å styre logikken for hvert Salesforce-event. Du kan lage en egen record handler eller bruke changeDataCaptureKafkaRecordHandler til å videresende hver payload, redusert basert på `WHITELIST_FILE` og med Id fra ChangeEventHeader som ID på Kafka-record.

6. Hvis whitelist brukes, plasseres en json-fil under mappen `resources/whitelist/<entity-navn>/<dev/prod>.json`. Whitelist-json
skal kun bestå av objekter og streng-primitive verdier. Angi feltene du vil inkludere med:
   - `ALL` for å inkludere hele feltet (enkeltverdi, objekt eller array)
   - `DATE_FROM_MILLIS` hvis du forventer en dato som kommer i Millis-format (long), for konvertering til ISO UTC

7. Sett `DEPLOY_APP`, `DEPLOY_CLUSTER` og `DEPLOY_NAMESPACE` i [main.yml](https://github.com/navikt/sf-pubsub/blob/main/.github/workflows/main.yml). Workflowen bruker konfigurasjonen i `.nais/<DEPLOY_NAMESPACE>/<DEPLOY_APP>/`. Sett `DEPLOY_APP: ALL` for å deploye alle appene med konfigurasjon for valgt cluster i det valgte namespacet. `main.yml` styrer hva som deployes og til hvilket cluster, uavhengig av hvilken branch du er i.

<details markdown="1">
<summary><strong>Flyt</strong></summary>

[![](https://mermaid.ink/img/pako:eNpNU91u2jAUfpUjXwcEaSFdLibRAP2hXauBerFQTQfiJFYSO7KddozyOHuH3ffFdmzatfKN7e_XtrxnW5VxFrO8Vs_bErWF1XQtASbpEmtucqW3HO5rtDRrYPbEpQVe11xDUqIsOEzRIiTY2k7zR-j1vsJ5eq6UNVZj268s9OCGG-JvlcxFAUY1sJzczJbzu-_J7Ofq7v4qCWAxmS8mxwWoAp5LYXktjH10Xc69bZLeta3m1pLXfbdZdpsebpSUrpEVNXzqu1Kt2Hpp4qXT9FZZixq46--BqQdm6VzUVnMakPPaWZdPwnzkA-1gZcWTF828aJ6uNEoX1XihNxVSlqrO6LS0D7wyvGl5TcUyX-71rzQVtw5s8Nhg7s0uUjoLJX04ef4C8wrfLhplpjmYnbGcAr32wmsv9w_E2FXOuH1zEbI4OMalY7xc4wtcpTeqKMjHdNTKmMcP-BsXL3D9juecguny6Y71DhqewQa3lcpzr7jykYt0rrQ1x1d4_QP1jmYevz7iLGCFFhmLre54wKhwg27J9o60ZrakQ6xZTNOM59jVds2CT9ADaoEbeknH8RoHuSKFVp3MjlLrHqBFTde1Zo5EZz5QdIvyh1LNezopipLFOdaGVl2boeVTgYXG5v8ueWRcJ-RtWTwcR96ExXv2i8VhNOp_GUdnNKLBaBieBGxHpLAffhlG0Xg0iIYhTU4PAfvtYwf9s9Fg5KDwdHR6Eo3DgPFMWKVvj9_s-AnY4R8C_yX7?type=png)](https://mermaid.live/edit#pako:eNpNU91u2jAUfpUjXwcEaSFdLibRAP2hXauBerFQTQfiJFYSO7KddozyOHuH3ffFdmzatfKN7e_XtrxnW5VxFrO8Vs_bErWF1XQtASbpEmtucqW3HO5rtDRrYPbEpQVe11xDUqIsOEzRIiTY2k7zR-j1vsJ5eq6UNVZj268s9OCGG-JvlcxFAUY1sJzczJbzu-_J7Ofq7v4qCWAxmS8mxwWoAp5LYXktjH10Xc69bZLeta3m1pLXfbdZdpsebpSUrpEVNXzqu1Kt2Hpp4qXT9FZZixq46--BqQdm6VzUVnMakPPaWZdPwnzkA-1gZcWTF828aJ6uNEoX1XihNxVSlqrO6LS0D7wyvGl5TcUyX-71rzQVtw5s8Nhg7s0uUjoLJX04ef4C8wrfLhplpjmYnbGcAr32wmsv9w_E2FXOuH1zEbI4OMalY7xc4wtcpTeqKMjHdNTKmMcP-BsXL3D9juecguny6Y71DhqewQa3lcpzr7jykYt0rrQ1x1d4_QP1jmYevz7iLGCFFhmLre54wKhwg27J9o60ZrakQ6xZTNOM59jVds2CT9ADaoEbeknH8RoHuSKFVp3MjlLrHqBFTde1Zo5EZz5QdIvyh1LNezopipLFOdaGVl2boeVTgYXG5v8ueWRcJ-RtWTwcR96ExXv2i8VhNOp_GUdnNKLBaBieBGxHpLAffhlG0Xg0iIYhTU4PAfvtYwf9s9Fg5KDwdHR6Eo3DgPFMWKVvj9_s-AnY4R8C_yX7)

</details>

## HTTP-filer for feilsøking

Bruk `toDebugMessage()` i stedet for `toMessage()` når du skriver HTTP-meldinger til `/tmp/files`. Funksjonen tar bare med et fast utvalg HTTP-headere. Den beholder URL og payload, så ikke bruk den på meldinger med token eller andre hemmeligheter der.

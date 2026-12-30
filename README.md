# InsightWheels

Web app full-stack sulla Formula 1: backend Spring Boot + PostgreSQL e frontend.

> Progetto in sviluppo. Rifacimento personale di un progetto nato durante un percorso academy.

## Scelte tecniche

### DTO come `record`, entity come classi

I dati delle API esterne arrivano nel database passando da due tipi di oggetti diversi:

```
API esterna ──JSON──► client ──DTO──► service di sync ──entity──► PostgreSQL
```

**I DTO sono `record`.** Un DTO ha un solo compito: rappresentare la risposta JSON e portarla
fino al service, senza logica e senza essere modificato. Il `record` è pensato proprio per questo:

- **meno codice**: `public record TimeDTO(Long millis, String time) {}` genera da solo campi,
  costruttore, metodi di lettura, `equals`, `hashCode` e `toString`;
- **immutabile**: i campi non si possono cambiare, quindi i dati ricevuti dall'API restano quelli arrivati;
- **supportato da Jackson**, che crea il record dal JSON chiamandone il costruttore
  (con `@JsonProperty` quando il nome della chiave è diverso da quello Java);
- **`toString` leggibile**, utile in fase di debug per vedere cosa è arrivato dall'API.

**Le entity JPA sono classi.** Hibernate ha bisogno di un costruttore vuoto e di campi modificabili:
crea l'oggetto e poi lo riempie, e durante la sync il service aggiorna le righe esistenti con i setter.
Un `record` non ha né l'uno né gli altri, quindi non può essere un'entity.

| | DTO | Entity |
|---|---|---|
| Tipo | `record` | `class` con `@Getter @Setter @NoArgsConstructor` (Lombok) |
| Modificabile | no | sì |
| Chi lo crea | Jackson, dal JSON | Hibernate, dal database |

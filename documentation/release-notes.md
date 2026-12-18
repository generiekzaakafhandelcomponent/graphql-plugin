# Release notes

Overzicht van wijzigingen per versie van de GraphQL plugin.

## 2.0.0

Vereist Valtimo 13.58.0 of hoger. De plugin is bijgewerkt naar Spring Boot 4 en Jackson 3 en werkt daardoor niet
meer met eerdere Valtimo-versies.

## 1.5.0

Nieuw:

- Actie `rest-post`: optionele eigenschap `handledStatusCodes` (kommagescheiden, bijv. `422,409`). Bij deze
  HTTP-foutcodes faalt de service task niet; de resultaat procesvariabele krijgt `{status, body}` zodat een gateway
  erop kan routeren. Andere foutcodes laten de taak falen zoals voorheen. Bestaande process links werken ongewijzigd.

## 1.4.0

Nieuw:

- Actie `rest-post` (REST POST): stuurt een JSON body naar `{restBaseUrl}/{path}` met het access token van de
  geconfigureerde `CLIENT_SECRET`- of `PRIVATE_KEY_JWT`-authenticatie en slaat het JSON-antwoord op in een
  procesvariabele. Value resolvers (bijv. `pv:caseId`) in de body worden op elk niveau opgelost, ook in arrays.
- Optionele configuratie-eigenschap `restBaseUrl`. Het access token wordt alleen naar deze host gestuurd; een absolute
  URL als `path` wordt geweigerd.
- Bij HTTP 401 van het REST endpoint wordt eenmalig opnieuw geprobeerd met een nieuw access token.

Opgelost:

- Access tokens voor eigen API's (bijv. `api://<app-id>`) werden geweigerd met "Access token is not an application
  token (idtyp=null)", omdat Entra ID de claim `idtyp` daar standaard weglaat. Een ontbrekende `idtyp` wordt nu
  geaccepteerd; tokens met `idtyp` anders dan `app` of met een `scp` claim (gebruikerstokens) worden nog steeds
  geweigerd.

Compatibiliteit:

- Bestaande configuraties en de actie `graphql-by-input` werken ongewijzigd. Er is geen datamigratie nodig.

## 1.3.1

Verbeterd:

- Foutmeldingen van het GraphQL endpoint tonen nu ook `path` en `extensions` van de fout, plus de namen van variabelen
  die `null` zijn (ook geneste, bijv. `input.name`). Waarden worden niet gelogd.

## 1.3.0

Nieuw:

- Keuze van het authenticatietype per configuratie (`authType`): `NONE`, `CLIENT_SECRET` of `PRIVATE_KEY_JWT`
- `PRIVATE_KEY_JWT`: OAuth2 client credentials met een ondertekende client assertion (certificaat) voor Microsoft
  Entra ID, met `tenantId`, `clientId`, `privateKey`, `certificate` en `resourceUri`
- `CLIENT_SECRET` zonder `tokenUrl` gebruikt Microsoft Entra ID met `tenantId` en `resourceUri`
- Validatie van de configuratie bij opslaan, met de naam van het ongeldige veld in de foutmelding
- Bij HTTP 401 van het GraphQL endpoint wordt eenmalig opnieuw geprobeerd met een nieuw access token
- Gelijktijdige service tasks delen één token request; 5xx- en netwerkfouten van het token endpoint worden tot 3 keer
  geprobeerd

Compatibiliteit:

- Bestaande configuraties zonder `authType` werken ongewijzigd (`CLIENT_SECRET` met `tokenUrl` als `tokenUrl` of
  `clientId` is ingevuld, anders `NONE`). Er is geen datamigratie nodig.
- Fouten van het token endpoint geven nu een `TokenRequestException` met de OAuth2 foutcode in plaats van de
  onderliggende HTTP-fout.

## 1.0.0

Eerste versie:

- Configuratie van een GraphQL endpoint (`graphqlUrl`)
- Optionele OAuth2 authenticatie via de client credentials flow (`tokenUrl`, `clientId`, `clientSecret`)
- Actie `graphql-by-input` voor het uitvoeren van GraphQL queries, met value resolving van variabelen (bijv. `pv:caseId`)

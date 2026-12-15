/*
 * Copyright 2026 Ritense BV, the Netherlands.
 *
 * Licensed under EUPL, Version 1.2 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://joinup.ec.europa.eu/collection/eupl/eupl-text-eupl-12
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

import {PluginSpecification} from "@valtimo/plugin";
import {GraphQLPluginConfigurationComponent} from "./components/graphql-plugin-configuration/graphql-plugin-configuration.component";
import {GRAPHQL_PLUGIN_LOGO_BASE64} from "./assets";
import {GraphQlByInputActionConfigurationComponent} from "./components/graphql-by-input-action-configuration/graphql-by-input-action-configuration.component";
import {RestPostActionConfigurationComponent} from "./components/rest-post-action-configuration/rest-post-action-configuration.component";

const graphqlPluginSpecification: PluginSpecification = {
  pluginId: "graphql-plugin",
  pluginConfigurationComponent: GraphQLPluginConfigurationComponent,
  pluginLogoBase64: GRAPHQL_PLUGIN_LOGO_BASE64,
  functionConfigurationComponents: {
    "graphql-by-input": GraphQlByInputActionConfigurationComponent,
    "rest-post": RestPostActionConfigurationComponent,
  },
  pluginTranslations: {
    nl: {
      title: "GraphQL Plugin",
      description: "Voer GraphQL queries uit op een geconfigureerd GraphQL endpoint.",
      configurationTitle: "Configuratienaam",
      graphqlUrl: "GraphQL endpoint URL",
      authType: "Authenticatie",
      authTypeNone: "Geen",
      authTypeClientSecret: "Client secret (OAuth2 client credentials)",
      authTypePrivateKeyJwt: "Certificaat (Microsoft Entra ID, private_key_jwt)",
      tokenUrl: "OAuth2 token URL",
      tokenUrlTooltip: "Alleen voor andere identity providers dan Microsoft Entra ID. Laat leeg voor Entra ID.",
      tenantId: "Tenant ID (directory ID)",
      clientId: "Client ID (application ID)",
      clientSecret: "Client secret",
      resourceUri: "Resource URI",
      resourceUriTooltip: "De API waarvoor een token wordt aangevraagd, bijv. https://graph.microsoft.com of api://<app-id>. De scope wordt {resourceUri}/.default.",
      privateKey: "Private key (PEM)",
      privateKeyTooltip: "RSA private key (minimaal 2048 bits) die bij het certificaat hoort. De private key blijft in Valtimo en wordt nooit naar Azure geüpload; alleen het certificaat wordt geüpload. PKCS#8 (BEGIN PRIVATE KEY) of PKCS#1 (BEGIN RSA PRIVATE KEY), zonder wachtwoord. Wordt versleuteld opgeslagen.",
      certificate: "Publiek certificaat (PEM)",
      certificateTooltip: "Het publieke certificaat dat bij de private key hoort en is geüpload onder Certificates & secrets van de Azure app registratie. Controleer de getoonde SHA-1 thumbprint met Azure.",
      certificateThumbprint: "SHA-1 thumbprint (vergelijk met Azure)",
      certificateExpiry: "Certificaat verloopt op",
      invalidTenantId: "Tenant ID moet een GUID zijn",
      invalidResourceUri: "Geef de resource URI op zonder /.default",
      invalidPrivateKey: "Verwacht een PEM private key (BEGIN PRIVATE KEY of BEGIN RSA PRIVATE KEY)",
      invalidCertificate: "Verwacht een PEM certificaat (BEGIN CERTIFICATE)",
      "graphql-by-input": "GraphQL via invoer",
      query: "GraphQL query",
      variables: "Variabelen (JSON)",
      resultProcessVariableName: "Resultaat procesvariabele",
      restBaseUrl: "REST basis-URL",
      restBaseUrlTooltip: "Optioneel, alleen voor de actie REST POST. Het access token wordt alleen naar deze host gestuurd; de actie voegt er een pad aan toe.",
      "rest-post": "REST POST",
      path: "Pad (relatief aan de REST basis-URL)",
      body: "Body (JSON, waarden mogen value resolvers zijn zoals pv:naam of doc:/pad)",
      handledStatusCodes: "Afgehandelde HTTP-foutcodes",
      handledStatusCodesTooltip: "Optioneel, kommagescheiden, bijv. 422,409. Bij deze statussen faalt de taak niet, maar krijgt de resultaat procesvariabele {status, body}, zodat een gateway erop kan routeren. Andere foutcodes laten de taak falen.",
    },
    en: {
      title: "GraphQL Plugin",
      description: "Execute GraphQL queries on a configured GraphQL endpoint.",
      configurationTitle: "Configuration Name",
      graphqlUrl: "GraphQL endpoint URL",
      authType: "Authentication",
      authTypeNone: "None",
      authTypeClientSecret: "Client secret (OAuth2 client credentials)",
      authTypePrivateKeyJwt: "Certificate (Microsoft Entra ID, private_key_jwt)",
      tokenUrl: "OAuth2 token URL",
      tokenUrlTooltip: "Only for identity providers other than Microsoft Entra ID. Leave empty for Entra ID.",
      tenantId: "Tenant ID (directory ID)",
      clientId: "Client ID (application ID)",
      clientSecret: "Client secret",
      resourceUri: "Resource URI",
      resourceUriTooltip: "The API to request a token for, e.g. https://graph.microsoft.com or api://<app-id>. The scope becomes {resourceUri}/.default.",
      privateKey: "Private key (PEM)",
      privateKeyTooltip: "RSA private key (at least 2048 bits) that belongs to the certificate. The private key stays in Valtimo and is never uploaded to Azure; only the certificate is uploaded. PKCS#8 (BEGIN PRIVATE KEY) or PKCS#1 (BEGIN RSA PRIVATE KEY), without passphrase. Stored encrypted.",
      certificate: "Public certificate (PEM)",
      certificateTooltip: "The public certificate that belongs to the private key, as uploaded under Certificates & secrets of the Azure app registration. Check the SHA-1 thumbprint shown below against Azure.",
      certificateThumbprint: "SHA-1 thumbprint (compare with Azure)",
      certificateExpiry: "Certificate expires on",
      invalidTenantId: "Tenant ID must be a GUID",
      invalidResourceUri: "Enter the resource URI without /.default",
      invalidPrivateKey: "Expected a PEM private key (BEGIN PRIVATE KEY or BEGIN RSA PRIVATE KEY)",
      invalidCertificate: "Expected a PEM certificate (BEGIN CERTIFICATE)",
      "graphql-by-input": "GraphQL by Input",
      query: "GraphQL query",
      variables: "Variables (JSON)",
      resultProcessVariableName: "Result process variable",
      restBaseUrl: "REST base URL",
      restBaseUrlTooltip: "Optional, only for the REST POST action. The access token is only sent to this host; the action appends a path.",
      "rest-post": "REST POST",
      path: "Path (relative to the REST base URL)",
      body: "Body (JSON, values may be value resolvers such as pv:name or doc:/path)",
      handledStatusCodes: "Handled HTTP error codes",
      handledStatusCodesTooltip: "Optional, comma-separated, e.g. 422,409. For these statuses the task does not fail; the result process variable gets {status, body} so a gateway can route on it. Other error codes fail the task.",
    },
  },
};

export {graphqlPluginSpecification};

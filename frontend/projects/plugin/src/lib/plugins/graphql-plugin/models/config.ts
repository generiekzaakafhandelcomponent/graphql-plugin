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

import {PluginConfigurationData} from "@valtimo/plugin";

type AuthType = "NONE" | "CLIENT_SECRET" | "PRIVATE_KEY_JWT";

interface GraphQLPluginConfig extends PluginConfigurationData {
  graphqlUrl: string;
  authType?: AuthType;
  tokenUrl?: string;
  tenantId?: string;
  clientId?: string;
  clientSecret?: string;
  privateKey?: string;
  certificate?: string;
  resourceUri?: string;
  restBaseUrl?: string;
}

interface GraphQlByInputActionConfig {
  query: string;
  variables?: string;
  resultProcessVariableName: string;
}

interface RestPostActionConfig {
  path: string;
  body?: string;
  resultProcessVariableName: string;
  handledStatusCodes?: string;
}

export {AuthType, GraphQLPluginConfig, GraphQlByInputActionConfig, RestPostActionConfig};

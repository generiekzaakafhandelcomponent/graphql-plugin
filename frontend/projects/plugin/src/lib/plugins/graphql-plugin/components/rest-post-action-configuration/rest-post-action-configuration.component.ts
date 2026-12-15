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

import {Component, EventEmitter, Input, OnDestroy, OnInit, Output} from "@angular/core";
import {FunctionConfigurationComponent} from "@valtimo/plugin";
import {EditorModel} from "@valtimo/components";
import {BehaviorSubject, combineLatest, Observable, Subscription, take} from "rxjs";
import {RestPostActionConfig} from "../../models";

@Component({
  standalone: false,
  selector: "valtimo-rest-post-action-configuration",
  templateUrl: "./rest-post-action-configuration.component.html",
})
export class RestPostActionConfigurationComponent implements FunctionConfigurationComponent, OnInit, OnDestroy {
  @Input() save$!: Observable<void>;
  @Input() disabled$!: Observable<boolean>;
  @Input() pluginId!: string;
  @Input() prefillConfiguration$!: Observable<RestPostActionConfig>;
  @Output() valid: EventEmitter<boolean> = new EventEmitter<boolean>();
  @Output() configuration: EventEmitter<RestPostActionConfig> = new EventEmitter<RestPostActionConfig>();

  readonly bodyModel$ = new BehaviorSubject<EditorModel>({value: "", language: "json"});
  readonly path$ = new BehaviorSubject<string>("");
  readonly resultProcessVariableName$ = new BehaviorSubject<string>("");
  readonly handledStatusCodes$ = new BehaviorSubject<string>("");

  private readonly body$ = new BehaviorSubject<string>("");
  private readonly valid$ = new BehaviorSubject<boolean>(false);
  private saveSubscription!: Subscription;
  private prefillSubscription!: Subscription;

  ngOnInit(): void {
    this.prefillSubscription = this.prefillConfiguration$?.pipe(take(1)).subscribe(config => {
      if (config) {
        this.path$.next(config.path ?? "");
        this.body$.next(config.body ?? "");
        this.resultProcessVariableName$.next(config.resultProcessVariableName ?? "");
        this.handledStatusCodes$.next(config.handledStatusCodes ?? "");
        this.bodyModel$.next({value: config.body ?? "", language: "json"});
      }
      this.emitValid();
    });

    this.saveSubscription = this.save$?.subscribe(() => {
      combineLatest([this.path$, this.body$, this.resultProcessVariableName$, this.handledStatusCodes$, this.valid$])
        .pipe(take(1))
        .subscribe(([path, body, resultProcessVariableName, handledStatusCodes, valid]) => {
          if (valid) {
            this.configuration.emit({
              path,
              body: body || undefined,
              resultProcessVariableName,
              handledStatusCodes: handledStatusCodes.trim() || undefined,
            });
          }
        });
    });
  }

  ngOnDestroy(): void {
    this.saveSubscription?.unsubscribe();
    this.prefillSubscription?.unsubscribe();
  }

  onPathChange(value: string): void {
    this.path$.next(value);
    this.emitValid();
  }

  onBodyChange(value: string): void {
    this.body$.next(value);
  }

  onResultVariableChange(value: string): void {
    this.resultProcessVariableName$.next(value);
    this.emitValid();
  }

  onHandledStatusCodesChange(value: string): void {
    this.handledStatusCodes$.next(value);
    this.emitValid();
  }

  private emitValid(): void {
    const valid = !!(
      this.path$.value?.trim() &&
      this.resultProcessVariableName$.value?.trim() &&
      /^\s*(\d{3}\s*(,\s*\d{3}\s*)*)?$/.test(this.handledStatusCodes$.value ?? "")
    );
    this.valid$.next(valid);
    this.valid.emit(valid);
  }
}

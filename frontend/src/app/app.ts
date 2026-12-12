import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { ConfirmDialogComponent } from './presentation/shared/components/confirm-dialog.component';
import { ToastComponent } from './presentation/shared/components/toast.component';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, ConfirmDialogComponent, ToastComponent],
  template: '<router-outlet /><app-confirm-dialog /><app-toast />',
})
export class App {}

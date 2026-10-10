import { Injectable } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { Observable } from 'rxjs';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog/confirm-dialog.component';

@Injectable({
    providedIn: 'root'
})
export class ConfirmDialogService {
    private static instance: ConfirmDialogService | null = null;

    constructor(public dialog: MatDialog) {
        ConfirmDialogService.instance = this;
    }

    public static getInstance() {
        return ConfirmDialogService.instance;
    }

    confirm(title: string, message: string): Observable<boolean> {
        const dialogRef = this.dialog.open(ConfirmDialogComponent, {
            width: '400px',
            disableClose: true,
            data: { title, message }
        });

        return dialogRef.afterClosed();
    }
}

import { HttpErrorResponse } from '@angular/common/http';
import { ErrorHandler, inject, Service } from '@angular/core';
import { ToastService } from './toast.service';

@Service()
export class ErrorHandlerService implements ErrorHandler {
    private toast = inject(ToastService);

    handleError(error: HttpErrorResponse): string {
        console.error(error)

        const message = this.getBackendMessage(error)
            ?? this.getDefaultMessage(error);

        this.toast.show('error', message);

        return message;
    }

    private getBackendMessage(
        error: HttpErrorResponse
    ): string | null {
        const message = error.error?.message;

        return typeof message === 'string' && message.trim()
            ? message
            : null;
    }

    private getDefaultMessage(error: HttpErrorResponse): string {
        if (error.status === 0) {
            return 'Unable to connect to the server. Please try again.';
        }

        switch (error.status) {
            case 400:
                return 'Invalid request. Please check your input.';
            case 401:
                return 'You are not authenticated. Please log in.';
            case 403:
                return 'You do not have permission to perform this action.';
            case 404:
                return 'The requested resource was not found.';
            case 409:
                return 'A conflict occurred.';
            case 422:
                return 'The submitted data is invalid.';
            case 500:
                return 'An unexpected server error occurred.';
            default:
                return 'Something went wrong. Please try again.';
        }
    }
}

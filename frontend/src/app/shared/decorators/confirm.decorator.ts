import { ConfirmDialogService } from "../../core/services/confirm-dialog.service";

export function Confirmable(
    title: string = 'Confirm Action', 
    message: string = 'Are you sure you want to proceed with this action?'
) {
    return function (target: any, propertyKey: string, descriptor: PropertyDescriptor) {
        const originalMethod = descriptor.value;

        descriptor.value = function (...args: any[]) {
            const confirmationService = ConfirmDialogService.getInstance()!

            confirmationService.confirm(title, message).subscribe((isConfirmed: boolean) => {
                if (isConfirmed) {
                    originalMethod.apply(this, args);
                }
            });
        };

        return descriptor;
    };
}
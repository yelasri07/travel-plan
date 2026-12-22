import { environment } from "./environment"

const url = environment.url
export const APIS = {
    auth: {
        login: `${url}/api/auth/login`,
        register: `${url}/api/auth/register`
    },
    user: {
        me: `${url}/api/users/me`,
        users: `${url}/api/users`
    },
    travel: {
        travel: `${url}/api/travels`
    },
    media: {
        media: `${url}/api/media`
    },
    payment: {
        methods: `${url}/api/payments/methods`,
        orders: `${url}/api/payments/orders`,
        users: `${url}/api/payments/users`,
        payments: `${url}/api/payments`,
    },
    payout: {
        withdrawal: `${url}/api/payouts/withdrawal`,
        status: `${url}/api/payouts/status`,
    },
    booking: {
        book: `${url}/api/booking`
    },
    feedback: {
        feedback: `${url}/api/feedback`
    },
    report: {
        reports: `${url}/api/reports`
    },
    recommendation: {
        me: `${url}/api/recommendations/me`
    },
    search: {
        search: `${url}/api/search`,
        autocomplete: `${url}/api/search/autocomplete`
    }
}

import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { APIS } from '../environments/APIs';
import { Media } from '../interfaces/media.interface';

@Service()
export class MediaService {
    private http = inject(HttpClient)

    submitMedia(files: FormData) {
        return this.http.post<Media[]>(APIS.media.media, files)
    }
}

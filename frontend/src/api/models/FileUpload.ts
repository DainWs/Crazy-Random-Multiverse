import { ServerUnreachableError } from '@/api/models/ApiException';

interface UploadOptions {
  /** Called with the share already sent, from 0 to 1. With 1 everything was sent, and only the answer is missing. */
  onProgress: (sentShare: number) => void;
  /** Aborting it stops the upload, which fails with the reason of the signal. */
  signal: AbortSignal;
}

/** Sends a file and gives its answer as `request` does. It uses XMLHttpRequest because `fetch` does not tell how much was sent. */
const uploadForm = (url: string, form: FormData, { onProgress, signal }: UploadOptions): Promise<Response> => {
  return new Promise((resolve, reject) => {
    signal.throwIfAborted();

    const upload = new XMLHttpRequest();
    const stop = () => upload.abort();
    signal.addEventListener('abort', stop);

    upload.upload.onprogress = (event) => onProgress(event.loaded / event.total);
    upload.upload.onload = () => onProgress(1);
    upload.onload = () => resolve(new Response(upload.responseText || null, { status: upload.status }));
    upload.onerror = () => reject(new ServerUnreachableError());
    upload.onabort = () => reject(signal.reason);
    upload.onloadend = () => signal.removeEventListener('abort', stop);

    upload.open('POST', url);
    upload.send(form);
  });
};

export type { UploadOptions };
export { uploadForm };

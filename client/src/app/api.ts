import {HttpClient,HttpInterceptorFn} from '@angular/common/http';
import {Injectable,inject} from '@angular/core';
import {firstValueFrom} from 'rxjs';
export type Role='CUSTOMER'|'OFFICER'|'ADMIN';
export type Status='SUBMITTED'|'UNDER_REVIEW'|'APPROVED'|'REJECTED'|'SETTLED';
export interface Session {token:string;id:number;name:string;email:string;role:Role}
export interface Policy {id:number;number:string;customerId:number;type:string;coverage:number;validFrom:string;validUntil:string}
export interface Claim {id:number;reference:string;customerId:number;policyId:number;amount:number;incidentDate:string;description:string;status:Status;riskScore:number;reviewNote:string|null;submittedAt:string;updatedAt:string;version:number}
export interface Doc {id:number;originalName:string;contentType:string;bytes:number;uploadedAt:string}
export interface Audit {actor:string;action:string;details:string;occurredAt:string}
export interface Settlement {claimId:number;paymentReference:string;amount:number;settledAt:string}
export interface Detail {claim:Claim;documents:Doc[];audit:Audit[];settlement:Settlement|null}
export interface Dashboard {total:number;open:number;approved:number;settled:number;rejected:number;settledAmount:number;statusCounts:Record<Status,number>}
export interface ClaimInput {policyId:number|null;amount:number|null;incidentDate:string;description:string}
let token='';
export function setToken(value:string){token=value;}
export const authInterceptor:HttpInterceptorFn=(req,next)=>next(token&&req.url.startsWith('/api/')?req.clone({setHeaders:{Authorization:'Bearer '+token}}):req);
@Injectable({providedIn:'root'})
export class Api {
  private http=inject(HttpClient);
  login(email:string,password:string){return firstValueFrom(this.http.post<Session>('/api/auth/login',{email,password}));}
  policies(){return firstValueFrom(this.http.get<Policy[]>('/api/policies'));}
  claims(){return firstValueFrom(this.http.get<Claim[]>('/api/claims'));}
  dashboard(){return firstValueFrom(this.http.get<Dashboard>('/api/dashboard'));}
  detail(id:number){return firstValueFrom(this.http.get<Detail>('/api/claims/'+id));}
  submit(input:ClaimInput){return firstValueFrom(this.http.post<Claim>('/api/claims',input));}
  transition(id:number,status:Status,note:string){return firstValueFrom(this.http.patch<Claim>('/api/claims/'+id+'/status',{status,note}));}
  settle(id:number,key:string){return firstValueFrom(this.http.post<Settlement>('/api/claims/'+id+'/settle',{}, {headers:{'Idempotency-Key':key}}));}
  upload(id:number,file:File){const form=new FormData();form.append('file',file);return firstValueFrom(this.http.post<Doc>('/api/claims/'+id+'/documents',form));}
  download(id:number,docId:number){return firstValueFrom(this.http.get('/api/claims/'+id+'/documents/'+docId,{responseType:'blob'}));}
}

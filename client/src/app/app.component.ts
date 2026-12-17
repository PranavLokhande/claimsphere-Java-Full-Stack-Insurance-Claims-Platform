import {Component,inject} from '@angular/core';
import {CommonModule} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {HttpErrorResponse} from '@angular/common/http';
import {Api,Session,Policy,Claim,Detail,Dashboard,ClaimInput,Status,Doc,setToken} from './api';

@Component({
 selector:'app-root',standalone:true,imports:[CommonModule,FormsModule],
 templateUrl:'./app.component.html'
})
export class AppComponent {
  private api=inject(Api);
  session:Session|null=null;
  page:'dashboard'|'claims'|'policies'='dashboard';
  email='customer@claimsphere.demo';password='Demo@12345';
  busy=false;error='';success='';search='';filter='ALL';
  policies:Policy[]=[];claims:Claim[]=[];dashboard:Dashboard|null=null;detail:Detail|null=null;
  creating=false;note='';selectedFile:File|null=null;settlementKeys=new Map<number,string>();
  form:ClaimInput=this.emptyForm();
  statuses:Status[]=['SUBMITTED','UNDER_REVIEW','APPROVED','REJECTED','SETTLED'];
  today=new Date().toISOString().slice(0,10);
  emptyForm():ClaimInput {return {policyId:null,amount:null,incidentDate:'',description:''};}
  demo(role:string){this.email=role+'@claimsphere.demo';this.password='Demo@12345';}
  get filtered(){const term=this.search.trim().toLowerCase();return this.claims.filter(c=>(this.filter==='ALL'||c.status===this.filter)&&(!term||[c.reference,c.description,c.status].some(s=>s.toLowerCase().includes(term))));}
  get pendingDocuments(){return this.detail&&this.session?.role==='CUSTOMER'&&['SUBMITTED','UNDER_REVIEW'].includes(this.detail.claim.status);}
  label(s:string){return s.replace(/_/g,' ').toLowerCase().replace(/^./,x=>x.toUpperCase());}
  policyName(id:number){return this.policies.find(p=>p.id===id)?.number||'Policy #'+id;}
  riskLabel(n:number){return n>=70?'High':n>=40?'Medium':'Low';}
  async login(){await this.run(async()=>{this.session=await this.api.login(this.email,this.password);setToken(this.session.token);await this.refresh();});}
  logout(){setToken('');this.session=null;this.detail=null;this.dashboard=null;this.claims=[];this.policies=[];this.page='dashboard';this.creating=false;this.form=this.emptyForm();this.search='';this.filter='ALL';this.error='';this.success='';this.note='';this.selectedFile=null;this.settlementKeys.clear();}
  async refresh(){const [policies,claims,dashboard]=await Promise.all([this.api.policies(),this.api.claims(),this.api.dashboard()]);this.policies=policies;this.claims=claims;this.dashboard=dashboard;}
  go(page:'dashboard'|'claims'|'policies'){this.page=page;this.detail=null;this.creating=false;this.error='';this.success='';}
  newClaim(){this.detail=null;this.creating=true;this.form=this.emptyForm();this.form.policyId=this.policies[0]?.id??null;this.error='';this.success='';}
  async submit(){await this.run(async()=>{const c=await this.api.submit(this.form);await this.refresh();this.creating=false;this.page='claims';this.detail=await this.api.detail(c.id);this.success='Claim submitted. Upload supporting documents below.';});}
  async open(c:Claim){this.creating=false;this.note='';this.selectedFile=null;await this.run(async()=>{this.detail=await this.api.detail(c.id);});}
  async transition(status:Status){const id=this.detail?.claim.id;if(!id)return;await this.run(async()=>{await this.api.transition(id,status,this.note);this.note='';await this.refresh();this.detail=await this.api.detail(id);this.success='Claim status updated.';});}
  async settle(){const id=this.detail?.claim.id;if(!id)return;const key=this.settlementKeys.get(id)||crypto.randomUUID();this.settlementKeys.set(id,key);await this.run(async()=>{await this.api.settle(id,key);await this.refresh();this.detail=await this.api.detail(id);this.success='Simulated settlement completed.';});}
  chooseFile(event:Event){this.selectedFile=(event.target as HTMLInputElement).files?.[0]??null;}
  async upload(){const id=this.detail?.claim.id;const file=this.selectedFile;if(!id||!file)return;await this.run(async()=>{await this.api.upload(id,file);this.selectedFile=null;this.detail=await this.api.detail(id);this.success='Document uploaded.';});}
  async download(doc:Doc){const id=this.detail?.claim.id;if(!id)return;await this.run(async()=>{const data=await this.api.download(id,doc.id);const url=URL.createObjectURL(data);const a=document.createElement('a');a.href=url;a.download=doc.originalName;a.click();setTimeout(()=>URL.revokeObjectURL(url),1000);});}
  async run(fn:()=>Promise<void>){if(this.busy)return;this.busy=true;this.error='';this.success='';try{await fn();}catch(e){if(e instanceof HttpErrorResponse){if(e.status===401&&this.session){this.logout();this.error='Session expired. Please sign in again.';}else this.error=e.error?.message||e.error?.detail|| (e.status===0?'Cannot reach the API. Start the Spring Boot server.': 'Request failed ('+e.status+')');}else this.error='Unexpected error. Please try again.';}finally{this.busy=false;}}
}

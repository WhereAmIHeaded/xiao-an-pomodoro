import { test, expect } from "@playwright/test";
test("refresh login, duration fields, task totals, grouped history, rename and delete", async ({page}) => {
 const errors:string[]=[];page.on("pageerror",e=>errors.push(e.message));
 const jwt=`header.${Buffer.from(JSON.stringify({exp:Math.floor(Date.now()/1000)+3600})).toString("base64url")}.signature`;
 let tasks=[{id:1,name:"Algorithms",status:"IN_PROGRESS",completedAt:null,studyNanos:105e9}];
 const records=[45,60].map((seconds,i)=>({id:i+10,lifecycle:"ENDED",studyDate:"2026-12-01",studyNanos:seconds*1e9,pauseNanos:0,startingTime:"",finishingTime:null,pausedAt:null,taskId:null,message:`Session note ${i+1}`,studyStatus:null,sessionTasks:[{id:i+1,taskId:1,studyNanos:seconds*1e9,pauseNanos:0,startingTime:"",finishingTime:null}]}));
 await page.route("**/api/**",async route=>{const r=route.request(),p=new URL(r.url()).pathname;let body:unknown={},status=200;
 if(p.includes("csrf-token"))body={headerName:"X-CSRF-TOKEN",token:"test"};
 else if(p.includes("auth/login"))body={user:{userId:999,name:"Preview"},jwtToken:jwt};
 else if(p.endsWith("/tasks/1")&&r.method()==="PATCH"){tasks[0].name=r.postDataJSON().name;body=tasks[0];}
 else if(p.endsWith("/tasks/1")&&r.method()==="DELETE"){tasks=[];records.forEach(s=>s.sessionTasks=[]);status=204;}
 else if(p.endsWith("/tasks/1"))body={task:tasks[0],sessionCount:2,segmentCount:2,studyDayCount:1,studyNanos:105e9,pauseNanos:0,days:[{date:"2026-12-01",sessionCount:2,segmentCount:2,studyNanos:105e9,pauseNanos:0}],sessions:records};
 else if(p.endsWith("/sessions/11") && r.method() === "PATCH") {
   const input = r.postDataJSON();
   expect(input.studyMillis).toBe(30000);
   expect(input.tasks).toEqual([{taskId:1,studyMillis:20000}]);
   records[1].studyNanos=input.studyMillis*1e6;
   records[1].sessionTasks[0].studyNanos=input.tasks[0].studyMillis*1e6;
   body=records[1];
 }
 else if(p.endsWith("/tasks"))body=tasks;
 else if(p.endsWith("/calendar"))body={days:[{date:"2026-12-01",sessionCount:2,studyNanos:105e9}],currentStreak:1,longestStreak:1};
 else if(p.includes("/days/"))body=records;
 await route.fulfill(status===204?{status}:{status,json:body});});
 await page.goto("/");await page.getByRole("button",{name:/Your study space Sign in to sync/}).click();await page.getByRole("textbox",{name:"Email",exact:true}).fill("preview@example.com");await page.getByLabel("Password",{exact:true}).fill("password");await page.getByRole("button",{name:"Sign in",exact:true}).click();await expect(page.getByRole("button",{name:/Start focusing/})).toBeEnabled();
 await page.reload();await expect(page.getByRole("button",{name:/Start focusing/})).toBeEnabled();await expect(page.getByRole("dialog")).toHaveCount(0);
 await page.getByRole("button",{name:/Start focusing/}).click();await page.getByRole("timer").click();const d=page.getByRole("dialog");
 await d.getByLabel("Hours",{exact:true}).fill("01");await d.getByLabel("Minutes",{exact:true}).fill("60");await d.getByLabel("Seconds",{exact:true}).fill("45");await d.getByRole("button",{name:"Save duration"}).click();await expect(d).toBeVisible();await d.getByLabel("Minutes",{exact:true}).fill("00");await d.getByRole("button",{name:"Save duration"}).click();await expect(page.getByRole("timer")).toHaveText("01:00:45");
 await page.getByRole("button",{name:"Task records",exact:true}).click();await expect(page.locator(".task-card-duration")).toHaveText("00:01:45");await page.locator(".task-record-card").getByRole("button",{name:"Edit",exact:true}).click();await d.getByLabel("Task name").fill("Algorithms revised");await d.getByRole("button",{name:"Save task"}).click();await page.locator(".task-record-card").getByRole("button",{name:/Algorithms revised/}).click();
 await expect(d.locator(".task-history-day")).toHaveCount(1);await expect(d.locator(".task-day-row")).toHaveCount(2);await expect(d.getByRole("button",{name:"Edit",exact:true})).toBeVisible();await expect(d.getByRole("button",{name:"Delete",exact:true})).toBeVisible();await page.screenshot({path:"test-results/task-history.png",fullPage:true});await d.getByRole("button",{name:/Session #11/}).click();await expect(page.locator("#session-11")).toBeFocused();await expect(page.locator(".records-sidebar")).toHaveCSS("width","350px");await page.screenshot({path:"test-results/records-calendar.png",fullPage:true});
 await page.locator("#session-11").getByRole("button",{name:"Edit session",exact:true}).click();
 await expect(d.getByRole("heading",{name:"Session tasks",exact:true})).toBeVisible();
 await expect(d.getByLabel("Task 1",{exact:true})).toHaveValue("1");
 await expect(d.getByLabel("Study seconds for task 1",{exact:true})).toHaveValue("60");
 await d.getByLabel("Study duration (seconds)",{exact:true}).fill("30");
 await expect(d.getByRole("alert")).toContainText("Task durations exceed");
 await d.getByRole("button",{name:"Save changes",exact:true}).click();
 await expect(d).toBeVisible();
 await d.getByLabel("Study seconds for task 1",{exact:true}).fill("20");
 await expect(d.getByRole("alert")).toHaveCount(0);
 await page.screenshot({path:"test-results/session-task-editor.png",fullPage:true});
 await d.getByRole("button",{name:"Save changes",exact:true}).click();
 await expect(d).toHaveCount(0);
 await expect(page.locator("#session-11 .session-summary strong")).toContainText("00:00:30");

 await page.getByRole("button",{name:"Task records",exact:true}).click();await page.locator(".task-record-card").getByRole("button",{name:/Algorithms revised/}).click();await d.getByRole("button",{name:"Delete",exact:true}).click();await d.getByRole("button",{name:"Delete task",exact:true}).click();await expect(page.locator(".task-record-card")).toHaveCount(0);await page.getByRole("button",{name:"Session records",exact:true}).click();await expect(page.locator(".day-session-card")).toHaveCount(2);await expect(page.locator("#session-11 .session-summary strong")).toContainText("00:00:30");
 await page.setViewportSize({width:390,height:844});expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBeTruthy();await page.screenshot({path:"test-results/records-mobile.png",fullPage:true});expect(errors).toEqual([]);
});

import { LangService } from './../lang.service';
import { Component, HostListener, Inject, OnInit ,OnDestroy} from "@angular/core";
import {
  FormBuilder,
  FormControl,
  FormGroup,
  Validators,
} from "@angular/forms";
import { ActivatedRoute, Router } from "@angular/router";
import { NgbModal } from "@ng-bootstrap/ng-bootstrap";
import { NotifierService } from "angular-notifier";
import { AuthService } from "../services/auth.service";
import { DOCUMENT } from '@angular/common';
import * as SockJS from "sockjs-client";
import { Stomp } from "@stomp/stompjs";
import { ToastrManager } from 'ng6-toastr-notifications';
import { WebsocketService } from '../services/websocket.service';
import { Subscription } from 'rxjs';
import { BehaviorSubject } from 'rxjs';

@Component({
  selector: "app-home",
  templateUrl: "./home.component.html",
  styleUrls: ["./home.component.scss"],
})
export class HomeComponent implements OnInit,OnDestroy {
  checkMenu: Boolean = false;
  user!: any;
  role!: any;
  private readonly notifier: NotifierService;
private notifierListSubject = new BehaviorSubject<any[]>([]);
  notifierList$ = this.notifierListSubject.asObservable();
  enquiryOptionEnable: boolean = false;

  roleScreen: any[] = [];
  resultScreen: any[] = [];
  notifierList: any = [];
  ImageURL = "../../assets/images/avatar/1.png";
  childOpen: any;
  langRoute: any;

  //Full Screen
  elem: any;
  toggleClass = 'ft-maximize';

  public stompClient: any;
  public msg: any = [];

  public config: any = {};
  private wsSub!: Subscription;

  constructor(
    private auth: AuthService,
    private router: Router,
    private lang: LangService,
    private route: ActivatedRoute,
    private modalService: NgbModal,
    notifierService: NotifierService,
    private formBuilder: FormBuilder,
    private toastr: ToastrManager,
    @Inject(DOCUMENT) private document: any,
    private ws: WebsocketService
  ) {
    this.notifier = notifierService;
    this.route.params.subscribe((params: any) => {
      let l = params["language"];
      lang.changeLang(l);
      this.langRoute = lang.getLanguage();
    })
    // this.initializeWebSocketConnection();
  }

  ngOnInit(): void {
    document.body.classList.remove('sidebar-collapse');
    if (this.auth.get_loginstatus()) {
      let d = localStorage.getItem("astarax_user");
      let r = localStorage.getItem("asatrax_role");
      if (d !== null && r !== null) {
        this.user = JSON.parse(d);
        if (this.user.imageUrl == undefined || this.user.imageUrl == null) {
          this.ImageURL = "/assets/images/avatar/avatar-1.png";
        } else {
          this.ImageURL = this.user.imageUrl;
        }
        this.role = JSON.parse(r);
        this.roleScreen = this.role["screens"];

        if (this.role.roleName == "Admin") {
          this.enquiryOptionEnable = true;
        } else {
          this.enquiryOptionEnable = false;
        }

        this.queryScreens();
        this.roleScreen.sort((a, b) => {
          if (a.screenId < b.screenId) return -1;
          else if (a.screenId > b.screenId) return 1;
          else return 0;
        });
      }

 this.notificationUnReadQuery();
    this.elem = document.documentElement;

  window.addEventListener('notification-updated', () => {
  this.refresh();
});

    // ✅ Connect WebSocket and listen for live notifications
    this.ws.connect();
    this.wsSub = this.ws.onMessage('/topic/notifications')
      .subscribe((msg: any) => {
        // Prepend to list so newest appears first (matching your sort by id desc)
        this.notifierList = [
          {
            subject: msg.type ?? 'Notification',
            description: msg.content,
            id: Date.now(),
            read: false
          },
          ...this.notifierList
        ];

        // ✅ Show toastr popup — matches your existing pattern
        this.toastr.infoToastr(msg.content, msg.type ?? 'New Notification', {
          positionClass: 'toast-bottom-right'
        });

        // ✅ Optional: play notification sound
        this.playSound();
      });
    }
    // this.initializeWebSocketConnection();


    this.notificationUnReadQuery();
    this.elem = document.documentElement;
  }

ngOnDestroy(): void {
    this.wsSub?.unsubscribe();
  }



  //Full Screen
  @HostListener('document:keydown.escape', ['$event']) onKeydownHandler(event: KeyboardEvent) {
    this.closeFullscreen();
  }
  openFullscreen() {
    if (this.elem.requestFullscreen) {
      this.elem.requestFullscreen();
      this.toggleClass = 'ft-minimize';
    } else if (this.elem.mozRequestFullScreen) {
      /* Firefox */
      this.elem.mozRequestFullScreen();
      this.toggleClass = 'ft-minimize';
    } else if (this.elem.webkitRequestFullscreen) {
      /* Chrome, Safari and Opera */
      this.elem.webkitRequestFullscreen();
      this.toggleClass = 'ft-minimize';
    } else if (this.elem.msRequestFullscreen) {
      /* IE/Edge */
      this.elem.msRequestFullscreen();
      this.toggleClass = 'ft-minimize';
    }
  }

  closeFullscreen() {
    if (this.document.exitFullscreen) {
      this.document.exitFullscreen();
      this.toggleClass = 'ft-maximize';
    } else if (this.document.mozCancelFullScreen) {
      /* Firefox */
      this.document.mozCancelFullScreen();
      this.toggleClass = 'ft-maximize';
    } else if (this.document.webkitExitFullscreen) {
      /* Chrome, Safari and Opera */
      this.document.webkitExitFullscreen();
      this.toggleClass = 'ft-maximize';
    } else if (this.document.msExitFullscreen) {
      /* IE/Edge */
      this.document.msExitFullscreen();
      this.toggleClass = 'ft-maximize';
    }
  }


  path!: string;
  notificationUnReadQuery() {
    this.auth.queryService("mynotifications/false", {}).then((data: any) => {
      this.notifierList = data;
      this.notifierList.sort((a: any, b: any) => b.id - a.id)
    });
  }

  // checkRoleAccess(path: string) {
  //   this.openNew(this.accessModel);

  //   if (path) {
  //   } else {
  //     this.openNew(this.accessModel);
  //   }
  // }

  screens: any[] = [];

  temp: any[] = [];

  keys: any = [];

  menuMap: any = {};

  private shouldHideFromSidebar(screen: any): boolean {
    const normalize = (value: any) =>
      String(value ?? "")
        .toLowerCase()
        .replace(/\s+/g, "")
        .replace(/[-_]/g, "");

    const screenName = normalize(screen?.screenName);
    const path = normalize(screen?.path);
    return (
      screenName.includes("maintance") ||
      screenName.includes("maintenance") ||
      path.includes("maintance") ||
      path.includes("maintenance")
    );
  }

  public queryScreens(): void {
    this.auth
      .queryService("all/screens", {})
      .then((data: any) => {
        this.temp = (Array.isArray(data) ? data : []).filter(
          (screen: any) => !this.shouldHideFromSidebar(screen)
        );
        this.resultScreen = [];
        this.roleScreen.forEach((elem: any) => {
          this.getScreenByID(elem.screenId);
        });

        this.resultScreen.sort((a, b) =>
          a.screenOrder > b.screenOrder ? 1 : -1
        );

        this.resultScreen.forEach((element) => {

          if (element.type == "MENU") {
            if (this.menuMap[element.screenId] == undefined) {
              this.keys.push(element.screenId);
              this.menuMap[element.screenId] = { menu: element, menus: [] };
             }
          }
        });

        this.resultScreen.forEach((element) => {
          if (element.type == "SUB_MENU") {
            let o = this.menuMap[element.menuId];

            if (o !== undefined) {
              o["menus"].push(element);
              this.getCheckMenu(element.menuId);
            }
          }
        });
        console.log("result" , this.menuMap);

      })
      .catch((err) => {
        console.log(err);
      });
  }

  getItem(k: any) {
    let d: any = document.getElementsByClassName("treeview-menu");
    if (d[0].style.display == "block") {
      d[0].style.display = "none";
    }
    let child: any = document.getElementById(k);
    if (child.style.display == "block") {
      child.style.display = "none";
    } else {
      child.style.display = "block";
    }
  }

  getMenuName(id: string) {
    let m = this.menuMap[id].menu;
    return m["screenName"];
  }


  getMenuPath(id: string) {
    let m = this.menuMap[id].menu;
    return m["path"];
  }

  /** Path for parent menu link when it has submenus; e.g. Report -> reports-overview so click lands on overview. */
  getMenuPathForParent(id: string): string | null {
    const path = this.getMenuPath(id);
    if (path) return path;
    const name = this.getMenuName(id) || '';
    if (name.toLowerCase() === 'report' || name.toLowerCase() === 'reports') return 'reports-overview';
    if (name.toLowerCase() === 'admin') return 'admin-overview';
    return null;
  }

  getMenuIcon(id: string) {
    let m = this.menuMap[id].menu;
    return m["icon"];
  }

  getCheckMenu(id: any) {
    if (this.menuMap[id] !== undefined) {
      let ary = this.menuMap[id].menus;
      if (ary.length >= 1) {
        return true;
      } else {
        return false;
      }
    }
    return false;
  }

  getScreenByID(screenId: any) {
    this.temp.forEach((t: any) => {
      if (t.screenId === screenId) {
        this.resultScreen.push(t);
      }
    });
  }

  //Fall Detect
  eventData: any = [];
  vetID: any;
  eventMap: any = [];
  public queryEvents(): void {
    this.auth.openSpinner();
    this.auth.queryService("events", {}).then((data: any) => {
      this.auth.closeSpinner();
      this.eventData = data;
      this.eventMap = [];
      const mergeById = (array1: any, array2: any) =>
        array1.map((itm: { veteranId: any; }) => ({
          ...array2.find((item: any) => (item.veteranId === itm.veteranId) && item),
          ...itm
        }));
      let eventMap = mergeById(this.eventData.eventList, this.eventData.veteranShortDetailList);
      this.eventData = eventMap;
      // this.playEmergency();
    }).catch((err: any) => {
      this.auth.closeSpinner();
      console.log(err);
    });
  }
  roomData: any;
  queryDetectLocation(event: any) {
    this.openFallDetect();
    this.auth.openSpinner();
    this.auth.queryService("rooms/" + event.veteranId + "/" + event.deviceId, {}).then((data: any) => {
      this.roomData = data;

      this.auth.closeSpinner();
    }).catch((err: any) => {
      this.auth.closeSpinner();
      console.log(err);
    });
  }
  openFallDetect() {
    const fallDt = document.getElementById("viewVetDet");
    fallDt?.classList.remove("control-fallDetect");
    fallDt?.classList.add("control-fallDetect-open");
    // this.audio.pause();
  }
  closeFallDetect() {
    const fallDt = document.getElementById("viewVetDet");
    fallDt?.classList.remove("control-fallDetect-open");
    fallDt?.classList.add("control-fallDetect");
  }


  classSidebarCollapse = false;

  public toggleField() {
    this.classSidebarCollapse = !this.classSidebarCollapse;
    return true;
  }

  logout() {
    this.auth.openSpinner();
    this.auth.set_loginstatus(false);
    this.auth
      .logout()
      .then(() => {
        // this.stopSocket();
        this.router.navigate(["/" + this.lang.getLanguage() + "/login"]);
        localStorage.clear();
      })
      .catch((err) => {
        console.log(err);
      })
      .finally(() => {
        this.auth.closeSpinner();
      });
  }

  public enquiryModal: any;
  public accessModel: any;

  openNew(content: any) {
    let d = { ariaLabelledBy: "modal-basic-title", size: "md" };
    this.modalService.open(content, d).result.then(
      (result: any) => {
        //this.closeResult = `Closed with: ${result}`; { size: 'lg' }
      },
      (reason: any) => {
        //this.closeResult = `Dismissed ${this.getDismissReason(reason)}`;
      }
    );
  }

  users: any = [];

  public queryUsersByRoleId(): void {
    this.auth
      .queryService("user_list_value/1657871046924", {})
      .then((data) => {
        this.users = data;
      })
      .catch((err) => {
        console.log(err);
      });
  }



  keyPress(event: any) {
    const pattern = /[0-9\+\-\ ]/;
    let inputChar = String.fromCharCode(event.charCode);
    if (event.keyCode != 8 && !pattern.test(inputChar)) {
      event.preventDefault();
    }
  }

  //Push Notification
  playSound() {
    let audio = new Audio();
    audio.src = "../../assets/audio/notification.mp3";
    audio.load();
    audio.play();
  }
  audio = new Audio();
  playEmergency() {

    this.audio.src = "../../assets/audio/emergency.mp3";
    this.audio.load();
    this.audio.play();
    this.audio.loop = true;
  }

  stopSocket() {
     this.stompClient.disconnect();
  }

  // initializeWebSocketConnection() {
  //   const serverUrl = this.auth.HOST_URL + "socket";
  //   const ws = new SockJS(serverUrl);
  //   this.stompClient = Stomp.over(ws);
  //   const that = this;
  //   this.stompClient.connect({}, function (frame: any) {
  //     that.stompClient.subscribe("/notifications/" + that.user.userId, (message: any) => {
  //       let notifyMessage = JSON.parse(message.body);
  //       that.notifierList.push(notifyMessage);
  //       that.toastr.infoToastr(notifyMessage.description, notifyMessage.subject, {
  //         positionClass: 'toast-bottom-right'
  //       });
  //     }
  //     );
  //   });
  // }
refresh(): void {
  this.auth.queryService('mynotifications/false', {}).then((data: any) => {
    const list = Array.isArray(data) ? data : [];

    list.sort((a: any, b: any) => b.id - a.id);

    // ✅ Update both local list + observable
    this.notifierList = list;
    this.notifierListSubject.next(list);
  });
}
}

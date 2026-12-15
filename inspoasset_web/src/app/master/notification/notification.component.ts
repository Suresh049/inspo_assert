import { LangService } from './../../lang.service';
import { Component, OnInit } from '@angular/core';
import { FormBuilder } from '@angular/forms';
import { AuthService } from '../../services/auth.service';
import { Router, ActivatedRoute } from '@angular/router';
import { DatePipe } from '@angular/common';

@Component({
  selector: 'app-notification',
  templateUrl: './notification.component.html',
  styleUrls: ['./notification.component.scss']
})
export class NotificationComponent implements OnInit {

  p = 1;
  masterSelected = false;
  checklist: any[] = [];
  checkedList: any;
 filterRead: 'all' | 'unread' | 'read' = 'all';

  constructor(
    private date: DatePipe,
    private formBuilder: FormBuilder,
    private lang: LangService,
    private route: ActivatedRoute,
    private auth: AuthService,
    private routes: Router
  ) {
    this.route.params.subscribe((params: any) => {
      const l = params['language'];
      this.lang.changeLang(l);
    });
  }

  ngOnInit(): void {
    this.onFilterChange();
  }

  trackById(_index: number, item: { id: number }): number {
    return item.id;
  }

  // onFilterChange(): void {
  //   if (this.filterRead === 'unread') {
  //     this.notificationUnReadQuery();
  //   } else {
  //     this.notificationQuery();
  //   }
  // }

  private normalizeList(data: any[]): any[] {
    return (Array.isArray(data) ? data : []).map((item: any) => ({
      ...item,
      isSelected: item.isSelected === true
    }));
  }

  notificationQuery(): void {
    this.auth.openSpinner();
    this.auth.queryService('mynotifications/false', {}).then((data: any) => {
      this.auth.closeSpinner();
      this.checklist = this.normalizeList(data);
      this.checklist.sort((a: any, b: any) => b.id - a.id);
      this.getCheckedItemList();
    }).catch(() => {
      this.auth.closeSpinner();
      this.checklist = [];
    });
  }

  notificationReadQuery(): void {
    this.auth.openSpinner();
    this.auth.queryService('mynotifications/true', {}).then((data: any) => {
      this.auth.closeSpinner();
      this.checklist = this.normalizeList(data);
      this.checklist.sort((a: any, b: any) => b.id - a.id);
      this.getCheckedItemList();
    }).catch(() => {
      this.auth.closeSpinner();
      this.checklist = [];
    });
  }

  notificationUnReadQuery(): void {
    this.auth.openSpinner();
    this.auth.queryService('mynotifications/false', {}).then((data: any) => {
      this.auth.closeSpinner();
      this.checklist = this.normalizeList(data);
      this.checklist.sort((a: any, b: any) => b.id - a.id);
      this.getCheckedItemList();
    }).catch(() => {
      this.auth.closeSpinner();
      this.checklist = [];
    });
  }

  // markRead(data: any): void {
  //   this.checklist.forEach((ele: any) => {
  //     if (ele.id === data.id && ele.read === false) {
  //       ele.read = true;
  //       this.auth.updateService('notification', ele).then(() => this.onFilterChange());
  //     }
  //   });
  // }
// markRead(data: any): void {
//   this.checklist.forEach((ele: any) => {
//     if (ele.id === data.id && ele.read === false) {
//       ele.read = true;
//       this.auth.updateService('notification', ele).then(() => {
//         this.onFilterChange();

//         // 🔔 Notify HomeComponent
//         window.dispatchEvent(new Event('notification-updated'));
//       });
//     }
//   });
// }
markRead(data: any): void {
  this.checklist.forEach((ele: any) => {
    if (ele.id === data.id) {
      // Toggle selection on row click
      ele.isSelected = !ele.isSelected;
     console.log('Row clicked:', ele);
      //if (ele.read === false) {
    //  ele.read = true;
        ele.read = ele.isSelected;
        this.auth.updateService('notification', ele).then(() => {
          this.onFilterChange();
          window.dispatchEvent(new Event('notification-updated'));
        });
    // }
    }
  });

  this.isAllSelected(); // update master checkbox state
}
  // updateReadData(data: any): void {
  //   data.read = true;
  //   this.auth.updateService('notification', data).then(() => this.onFilterChange());
  // }
updateReadData(data: any): void {
  data.read = true;
  this.auth.updateService('notification', data).then(() => {
    this.onFilterChange();

    // 🔔 Notify HomeComponent
    window.dispatchEvent(new Event('notification-updated'));
  });
}
  // markReadOnclick(_event: any): void {
  //   if (!this.checklist?.length) return;
  //   const promises: Promise<any>[] = [];
  //   this.checklist.forEach((ele: any) => {
  //     if (ele.isSelected === true && ele.read === false) {
  //       ele.read = true;
  //       promises.push(this.auth.updateService('notification', ele));
  //     }
  //   });
  //   if (promises.length) {
  //     Promise.all(promises).then(() => this.onFilterChange());
  //   }
  //   this.getCheckedItemList();
  // }
markReadOnclick(): void {
  if (!this.checklist?.length) return;

  const promises: Promise<any>[] = [];

  this.checklist.forEach((ele: any) => {
    if (ele.isSelected === true && ele.read === false) {
      ele.read = true;
      promises.push(this.auth.updateService('notification', ele));
    }
  });

  if (promises.length) {
    Promise.all(promises).then(() => {
      this.onFilterChange();

      // 🔔 Notify HomeComponent
      window.dispatchEvent(new Event('notification-updated'));
    });
  }

  this.getCheckedItemList();
}
  checkUncheckAll(): void {
    if (!this.checklist?.length) return;
    this.checklist.forEach((item: any) => (item.isSelected = this.masterSelected));
    this.getCheckedItemList();
  }

  isAllSelected(): void {
    this.masterSelected = this.checklist?.length > 0 && this.checklist.every((item: any) => item.isSelected === true);
    this.getCheckedItemList();
  }

  getCheckedItemList(): void {
    this.checkedList = this.checklist?.filter((item: any) => item.isSelected) ?? [];
    this.checkedList = JSON.stringify(this.checkedList);
  }



onFilterChange(): void {
  switch (this.filterRead) {
    case 'unread':
      this.fetchNotifications('false');   // unread = false
      break;
    case 'read':
      this.fetchNotifications('true');    // read = true
      break;
    default:
      this.fetchNotifications('all');     // all notifications
      break;
  }
}

private fetchNotifications(readParam: 'true' | 'false' | 'all'): void {
  this.auth.openSpinner();
  this.auth.queryService(`mynotifications/${readParam}`, {}).then((data: any) => {
    this.auth.closeSpinner();
   // this.checklist = this.normalizeList(data);
      this.checklist = this.normalizeList(data).map((item: any) => ({
      ...item,
      isSelected: item.read
    }));
    this.checklist.sort((a: any, b: any) => b.id - a.id);
    this.getCheckedItemList();
  }).catch(() => {
    this.auth.closeSpinner();
    this.checklist = [];
  });
}
}

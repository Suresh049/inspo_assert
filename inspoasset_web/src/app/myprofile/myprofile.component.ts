import { LangService } from "./../lang.service";
import { Component, OnInit } from "@angular/core";
import {
  Validators,
  FormBuilder,
  FormGroup,
  FormControl,
  FormArray,
  ValidationErrors,
  AbstractControl,
} from "@angular/forms";
import { AuthService } from "../services/auth.service";
import { ActivatedRoute, Router } from "@angular/router";
import { User } from "../data/user";
import { NotifierService } from "angular-notifier";
import { ValidatorFn } from "@angular/forms";
import { NgxImageCompressService } from "ngx-image-compress";
import { NgbModal, ModalDismissReasons } from "@ng-bootstrap/ng-bootstrap";
import { DatePipe } from "@angular/common";

@Component({
  selector: "app-myprofile",
  templateUrl: "./myprofile.component.html",
  styleUrls: ["./myprofile.component.css"],
})
export class MyprofileComponent implements OnInit {
  profileForm!: FormGroup;
  profileUpdateForm!: FormGroup;
  uploadForm!: FormGroup;
  user = new User();
  role!: any;
  events: any[] = [];
  imageUpload: any[] = [];
  userInfo: any;


  personalDetailsForm: any;
  


  private readonly notifier: NotifierService;
  langRoute: any;

  Countries: any[] = [];
  states: any[] = [];
  cities: any[] = [];
  territories: any[] = [];
  stateCode: any;
  pdTerritories: any[] = [];

  constructor(
    private formBuilder: FormBuilder,
    notifierService: NotifierService,
    private auth: AuthService,
    private lang: LangService,
    private route: ActivatedRoute,
    private routes: Router,
    public datePipe: DatePipe,
    private modalService: NgbModal,
    private imageCompress: NgxImageCompressService
  ) {
    this.notifier = notifierService;
    this.route.params.subscribe((params: any) => {
      let l = params["language"];
      this.langRoute = l;
      lang.changeLang(l);
    });
   
  }

  

  ngOnInit() {
    //ROLL ID
    if (this.auth.get_loginstatus()) {
      let d = localStorage.getItem("astarax_user");
      let r = localStorage.getItem("asatrax_role");
      if (d !== null && r !== null) {
        this.user = JSON.parse(d);
        this.role = JSON.parse(r);
      }
    }

   
    this.personalDetailsForm = this.formBuilder.group({
      imageUrl: [null],
      firstName: new FormControl(null, [
        Validators.required,
        this.noWhitespaceValidator(),
      ]),
      lastName: new FormControl(null, [
        Validators.required,
        this.noWhitespaceValidator(),
      ]),
      email: [null],
      phoneNo: [{ value: "" }, Validators.required],
      address: [null],
      address1: [null],
      country: ["", [Validators.required]],
      state: ["", [Validators.required]],
      city: ["", [Validators.required]],
      pinCode: ["", [Validators.required]],
      territory: [null],
      govtType: [null],
      govtId: [null],
      proofId: [null],
      proofType: [null],
      aboutYourShelf: [null],
    });





    this.uploadForm = this.formBuilder.group({
      file: [""],
    });

    this.queryUserInfo();
    this.queryCountry();
    this.onSelect(Event);
    



    let result: any;
  }

  

  public queryUserInfo(): void {
    this.auth
      .queryService("myProfile")
      .then((data: any) => {
        this.userInfo = data;

        //Personal Details Patch
        this.personalDetailsForm.patchValue(this.userInfo.data.user);

       

        this.getStates(Event);
        this.getCity(Event);
        this.auth
          .queryService(
            "territories/" + this.personalDetailsForm.value.city,
            {}
          )
          .then((data: any) => {
            let vetTempTerritory = data;
            this.territories = [];

            vetTempTerritory.forEach((element: any) => {
              this.territories.push(element);
            });
          })
          .catch((err) => {
            console.log(err);
          });
      })
      .catch((err) => {
        console.log(err);
      });
  }

  getValue(event: any) {
    let data: any = {};
    data.deviceId = event;
  
  }




  public queryCountry(): void {
    this.auth
      .queryService("countries", {})
      .then((data: any) => {
        let _tmpCountries = data;
        _tmpCountries.sort((a:any, b:any) => (a.countryName < b.countryName ) ? -1 : 1);

        this.Countries = [];

        this.Countries.push({
          countryCode: null,
          countryName: "Select country",
        });

        _tmpCountries.forEach((element: any) => {
          this.Countries.push(element);
        });

      })
      .catch((err) => {
        console.log(err);
      });
  }
  getStates(event: any) {
    const o = this.personalDetailsForm.value;
    this.auth
      .queryService("state/country/" + (o.country ?? ""), {})
      .then((data: any) => {
        let _tmpStates = data;

        if(_tmpStates != undefined && _tmpStates != null){
          _tmpStates.sort((a:any, b:any) => (a.stateName < b.stateName ) ? -1 : 1);

          this.states = [];
  
          this.states.push({
            stateCode: "",
            stateName: "Select State",
          });
  
          _tmpStates.forEach((element: any) => {
            this.states.push(element);
          });
        }

      

      })
      .catch((err) => {
        console.log(err);
      });
  }
  getCity(event: any) {
    let o = this.personalDetailsForm.value;
    this.auth
      .queryService("city/state/" + o.state, {})
      .then((data: any) => {
        let tempCity = data;

        if(tempCity != undefined && tempCity != null){
          tempCity.sort((a:any, b:any) => (a.cityName < b.cityName ) ? -1 : 1);
          this.cities = [];
          this.cities.push({
            cityCode: null,
            cityName: "Select city",
          });
          tempCity.forEach((element: any) => {
            this.cities.push(element);
          });
        }


       
      })
      .catch((err) => {
        console.log(err);
      });
  }



  //FORM CONTROLS VALIDATION
  get addressControls() {
    return (this.personalDetailsForm.get("address") as FormGroup).controls;
  }
  //VALIDATORS
  keyPressNumbers(event: any) {
    var charCode = event.which ? event.which : event.keyCode;
    // Only Numbers 0-9
    if (charCode < 48 || charCode > 57) {
      event.preventDefault();
      return false;
    } else {
      return true;
    }
  }
  keyPressAlphaNumericWithCharacters(event: any) {
    var inp = String.fromCharCode(event.keyCode);
    if (/[a-zA-Z0-9-]/.test(inp)) {
      return true;
    } else {
      event.preventDefault();
      return false;
    }
  }





  // insurance end //

  sT_dr:any
  eT_dr:any;


  update() {
    if (!this.userInfo?.data) return;
    this.userInfo.data.user = this.personalDetailsForm.value;

    if (this.personalDetailsForm.valid) {
      this.auth
        .createService("updateMyProfile", this.userInfo.data)
        .then((data: any) => {
          const response = data;
          if (response.code === "0000") {
            this.notifier.notify("success", "Profile updated.");
          }
        })
        .catch((err) => {
          console.log(err);
        });
    } else {
      this.personalDetailsForm.markAllAsTouched();
    }
  }

  profileUpdate() {

    let obj = this.profileForm.value;
    obj["userId"] = this.user.userId;
    this.auth
      .updateService("user-profile-image", obj)
      .then((data: any) => {
        let response = data;
        if (response.code === "0000") {
          this.notifier.notify("success", "Profile updated.");
        }
      })
      .catch((err) => {
        console.log(err);
      });
  }

  onFileSelect(event: any, allowedType: string, key: string) {
    if (event.target.files.length > 0) {
      if (key == "profileImage" && event.target.files[0].size < 300000) {
      const file = event.target.files[0];
      var upId = file.name.split(".").pop();
      this.uploadForm.get("file")?.setValue(file);
      this.onFileSubmit();
      } else if (key == "profileImage") {
        this.notifier.notify("error", "File size should be below 300 kb");
      }
    }
  }
  ImageURL: string = "/assets/images/avatar/avatar-1.png";

  onFileSubmit() {
    if (this.uploadForm != null && this.uploadForm.valid) {
      const formData = new FormData();
      formData.append("file", this.uploadForm.get("file")?.value);
      this.auth
        .upload_(formData)
        .then((data: any) => {
          let dd = data;
          this.auth.closeSpinner();
          let result = dd.data;
          this.ImageURL = result.url;
          this.personalDetailsForm.patchValue({
            imageUrl: result.url,
          });
        })
        .catch((err: any) => {
          console.log(err);
        });
    } else if (this.uploadForm != null) {
      Object.keys(this.uploadForm.controls).forEach((field) => {
        const control = this.uploadForm.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
    }
  }

 


  public onSelect(event: any) {
    event = event;
    let index = parseInt(event) + 0;
   
  }

  noWhitespaceValidator(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const isWhitespace = (control.value || "").trim().length === 0;
      return isWhitespace ? { whitespace: true } : null;
    };
  }

  onPaste(event: any) {
    var text = event.clipboardData.getData("text/plain");
    if (!/^[a-zA-Z0-9]*$/.test(text)) {
      this.notifier.notify("error", "Only alphanumeric characters.");
      // console.error('paste of "'+text+'" prevented')
      event.preventDefault();
    }
  } 
}

import { LangService } from "./../../lang.service";
import { Component, OnInit } from "@angular/core";
import {
  Validators,
  FormBuilder,
  FormGroup, 
  FormControl, 
} from "@angular/forms";
import { AuthService } from "../../services/auth.service";
import { Router, ActivatedRoute } from "@angular/router";
import { User } from "../../data/user";
import { NotifierService } from "angular-notifier";
import { LocationStrategy } from "@angular/common";
import { HttpClient } from "@angular/common/http";
import { DatePipe } from "@angular/common";

@Component({
  selector: 'app-org-details',
  templateUrl: './org-details.component.html',
  styleUrls: ['./org-details.component.scss']
})
export class OrgDetailsComponent implements OnInit {

  public birthdate: string | any;
  public age: number | any;
  bday = new Date();

  minDate: Date | any;
  maxDate:Date|any;
  date: any;

  validAge: any;
  value!: number;

  orgDetailsForm !: FormGroup;

  organizationDetailsForm:any;


  channelPartnerForm: any;
  user = new User();

  url = "";
  fileinput = "";
  url2 = "";

  img: string[] = [];

  langRoute: any;

  role!: any;
  images: string[] = [];
  imageURL: string = "/assets/images/avatar/organization.png";
  uploadForm!: FormGroup;

  Countries: any[] = [];
  states: any[] = [];
  cities: any[] = [];
  territories: any[] = [];

  dob = new Date();

  submitFlag = false;
  stateCode: any;
  notifier: NotifierService;
  files1: any;

  constructor(
    private formBuilder: FormBuilder,
    private auth: AuthService,
    private route: ActivatedRoute,
    private lang: LangService,
    private routes: Router,
    private Location: LocationStrategy,
    notifierService: NotifierService,
    private http: HttpClient,
    public datePipe: DatePipe
  ) {
    this.notifier = notifierService;
    history.pushState(null, window.location.href);

    this.Location.onPopState(() => {
      history.pushState(null, window.location.href);
    });

    this.route.params.subscribe((params: any) => {
      let l = params["language"];
      lang.changeLang(l);
      this.langRoute = lang.getLanguage();
    });

  }

  ngOnInit(): void {
    if (this.auth.get_loginstatus()) {
      let d = localStorage.getItem("astarax_user");
      let r = localStorage.getItem("welldercare_role");
      if (d !== null && r !== null) {
        this.user = JSON.parse(d);
        this.role = JSON.parse(r);
      }
    }

    this.queryCountry();

    this.orgDetailsForm = this.formBuilder.group({
        logo: [null, Validators.required],
        website: [null, Validators.required],
        industry: [null, Validators.required],
        employes: [null, Validators.required],
        plan:['Trial', Validators.required],
        address: this.formBuilder.group({ 
          address1: ["", [Validators.required]], 
          country: [null, [Validators.required]],
          state: [null, [Validators.required]],
          city: [null, [Validators.required]],
          pinCode: [null, [Validators.required]],
          territory: [null, [Validators.required]],
        }),
      }),

    this.orgDetailsForm.get('plan')?.disable();
      

    this.uploadForm = this.formBuilder.group({
      file: [""],
    });

 
  }

  get addressControls() {
    return (this.orgDetailsForm.get("address") as FormGroup).controls;
  }

  keyPressNumbers(event: any) {
    var charCode = event.which ? event.which : event.keyCode;
    if (charCode < 48 || charCode > 57) {
      event.preventDefault();
      return false;
    } else {
      return true;
    }
  }

  public queryCountry(): void {
    this.auth
      .queryService("countries", {})
      .then((data: any) => {
        let _tmpCountries = data;
        _tmpCountries.sort((a:any, b:any) => (a.countryName < b.countryName ) ? -1 : 1)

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
    let o = this.orgDetailsForm.value;
    this.auth
      .queryService("state/country/" + o.address.country, {})
      .then((data: any) => {
        let _tmpStates = data;
        _tmpStates.sort((a:any, b:any) => (a.stateName < b.stateName ) ? -1 : 1)

        this.states = [];

        this.states.push({
          stateCode: null,
          stateName: "Select State",
        });

        _tmpStates.forEach((element: any) => {
          this.states.push(element);
        });
        this.addressControls["state"].reset();
        this.addressControls["city"].reset();
        this.addressControls["territory"].reset();
      })
      .catch((err) => {
        console.log(err);
      });
  }

  getCity(event: any) {
    let o = this.orgDetailsForm.value;
    this.auth
      .queryService("city/state/" + o.address.state, {})
      .then((data: any) => {
        let tempCity = data;
        tempCity.sort((a:any, b:any) => (a.cityName < b.cityName ) ? -1 : 1)

        this.cities = [];

        this.cities.push({
          cityCode: null,
          cityName: "Select city",
        });

        tempCity.forEach((element: any) => {
          this.cities.push(element);
        });
        // this.addressControls.city.reset();
        // this.addressControls.territory.reset();

      })
      .catch((err) => {
        console.log(err);
      });
  }


  getTerritory(event: any) {
    let o = this.orgDetailsForm.value;
    this.auth
      .queryService("territories/" + event, {})
      .then((data: any) => {
        let tempTerritory = data;
        tempTerritory.sort((a:any, b:any) => (a.territoryName < b.territoryName ) ? -1 : 1)

        this.territories = [];

        this.territories.push({
          territoryCode: null,
          territoryName: "Select territory",
        });
        tempTerritory.forEach((element: any) => {
          this.territories.push(element);
        });
        // this.addressControls.territory.reset();

      })
      .catch((err) => {
        console.log(err);
      });
  }

  submitForm() {
    console.log("form value -->", this.orgDetailsForm.value);
      this.auth.openSpinner();
      this.auth
        .updateService("update-organization", this.orgDetailsForm.value)
        .then((data: any) => {
          this.auth.closeSpinner();
          this.notifier.notify("success","Organization saved successfully");
          this.routes.navigate([
            "/" + this.lang.getLanguage() + "/otp-validation/dashboard",
          ]);
        })
        .catch((err) => {
          this.auth.closeSpinner();
          console.log(err);
        });

  }


    //FILE UPLOAD
    ImageURL: string = "/assets/images/avatar/avatar-1.png";
    onFileSelect(event: any, allowedType: string, key: string) {
      if (event.target.files && event.target.files.length > 0) {
      if (key == "logo" && event.target.files[0].size < 300000) {
        const file = event.target.files[0] as File;
        var upId = file.name.split(".").pop();
        this.uploadForm.get("file")?.setValue(file);
        this.onFileSubmit(key);
      }
      }
    }


  imageMap: any = {};
  onFileSubmit(key: string) {
    if (this.uploadForm != null && this.uploadForm.valid) {
      const formData = new FormData();
      formData.append("file", this.uploadForm.get("file")?.value);
      this.auth
        .upload_(formData)
        .then((data: any) => {
          let dd = data;
          this.auth.closeSpinner();
          let result = dd.data;
          this.imageMap[key] = result.url;
           if (key == "logo") {
            this.ImageURL = result.url;
            this.orgDetailsForm.patchValue({
              logo: result.url,
            });
          }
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

}

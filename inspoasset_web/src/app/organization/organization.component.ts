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
  selector: 'app-organization',
  templateUrl: './organization.component.html',
  styleUrls: ['./organization.component.scss']
})
export class OrganizationComponent implements OnInit {

  user = new User();
  role!: any;
  events: any[] = [];
  imageUpload: any[] = [];
  userInfo: any;
  onBoard: any;
  minDate: any;
  maxDate: any;
  minYear: any;
  maxYear: any;

  orgDetailsUpdateForm: any;
  uploadForm: any;

  private readonly notifier: NotifierService;
  langRoute: any;
  Countries: any;
  states: any;
  cities: any;
  territories: any;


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
    this.minDate = new Date();
    this.maxDate = new Date();
    this.minDate.setFullYear(this.minDate.getFullYear() - 21);
    this.maxDate.setDate(this.maxDate.getDate() + 7);
  }

  ngOnInit() {

    this.queryOrgDetailsData();
    this.queryCountry();
    this.orgDetailsUpdateForm = this.formBuilder.group({
      orgId: [null],
      logo: [null, Validators.required],
      orgName: [null, Validators.required],
      website: [null, Validators.required],
      industry: [null, Validators.required],
      employes: [null, Validators.required],
      plan: [null, Validators.required],
      timezone: [null, [Validators.required]],
      dateFormat: [null, [Validators.required]],
      currency: [null, [Validators.required]],
      address: this.formBuilder.group({
        address1: ["", [Validators.required]],
        address2: ["", [Validators.required]],
        country: [null, [Validators.required]],
        state: [null, [Validators.required]],
        city: [null, [Validators.required]],
        pinCode: [null, [Validators.required]],
      }),
    }),


      this.uploadForm = this.formBuilder.group({
        file: [""],
      });

  }

  get addressControls() {
    return (this.orgDetailsUpdateForm.get("address") as FormGroup).controls;
  }

  public queryCountry(): void {
    this.auth
      .queryService("countries", {})
      .then((data: any) => {
        let _tmpCountries = data;
        _tmpCountries.sort((a: any, b: any) => (a.countryName < b.countryName) ? -1 : 1)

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
    let o = this.orgDetailsUpdateForm.value;
    this.auth
      .queryService("state/country/" + o.address.country, {})
      .then((data: any) => {
        let _tmpStates = data;
        _tmpStates.sort((a: any, b: any) => (a.stateName < b.stateName) ? -1 : 1)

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
    let o = this.orgDetailsUpdateForm.value;
    this.auth
      .queryService("city/state/" + o.address.state, {})
      .then((data: any) => {
        let tempCity = data;
        tempCity.sort((a: any, b: any) => (a.cityName < b.cityName) ? -1 : 1)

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
    let o = this.orgDetailsUpdateForm.value;
    this.auth
      .queryService("territories/" + event, {})
      .then((data: any) => {
        let tempTerritory = data;
        tempTerritory.sort((a: any, b: any) => (a.territoryName < b.territoryName) ? -1 : 1)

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

  keyPressNumbers(event: any) {
    var charCode = event.which ? event.which : event.keyCode;
    if (charCode < 48 || charCode > 57) {
      event.preventDefault();
      return false;
    } else {
      return true;
    }
  }


  orgDetails: any;

  public queryOrgDetailsData(): void {
    this.auth
      .queryService("orgdetails")
      .then((data: any) => {
        this.orgDetails = data;

        this.ImageURL = data.logo;

        //Personal Details Patch
        this.orgDetailsUpdateForm.patchValue(data);
      });

  }


  onFileSelect(event: any, allowedType: string, key: string) {
    if (event.target.files.length > 0) {
      if (key == "logo" && event.target.files[0].size < 300000) {
        const file = event.target.files[0];
        var upId = file.name.split(".").pop();
        this.uploadForm.get("file")?.setValue(file);
        this.onFileSubmit();
      } else if (key == "logo") {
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
          this.orgDetailsUpdateForm.patchValue({
            logo: result.url,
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

  updateProfile() {

    this.orgDetails = this.orgDetailsUpdateForm.value;

    console.log(" this.orgDetails", this.orgDetails);

    console.log(" this.orgDetailsUpdateForm.value", this.orgDetailsUpdateForm.value);

    if (this.orgDetailsUpdateForm.valid) {
      this.auth
        .updateService("organization", this.orgDetailsUpdateForm.value)
        .then((data: any) => {
          let response = data;
          if (response.code === "0000") {
            this.notifier.notify("success", "Organization updated.");
            this.queryOrgDetailsData();
          }
        })
        .catch((err) => {
          console.log(err);
        });
    }
  }

}

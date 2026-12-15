export class highChartsDatabase{

  static readonly ASSET_STATE_CHART = [
    {
      name: 'In Use',
      y: 63.06,
      color: '#72c052',
    },
    {
      name: 'In Store',
      y: 19.84,
      color: '#72c052',

    },
    {
      name: 'In Repair',
      y: 4.18,
      color: '#72c052',
    },
    {
      name: 'In Damage',
      y: 4.12,
      color: '#72c052',
    },
    {
      name: 'Expired',
      y: 2.33,
      color: '#72c052',

    },
    {
      name: 'Stolen',
      y: 0.45,
      color: '#72c052',

    },
    {
      name: 'Disposed',
      y: 1.582,
      color: '#72c052',

    }
  ]

  static readonly MANUFACTURER_CHART =  [
      {
        name: 'Hewlett-Packard',
        y: 70.67,
        // sliced: true,
        color: '#081c15',
        // selected: true
      }, {
        name: '	Lenovo',
        color: '#b7e4c7',
        y: 14.77
      }, {
        name: 'Nissan',
        color: '#95d5b2',
        y: 4.86
      }, {
        name: '	Intel',
        color: '#74c69d',
        y: 2.63
      }, {
        name: 'Dell',
        color: '#52b788',
        y: 1.53
      }, {
        name: 'Opera',
        color: '#40916c',
        y: 1.40
      }, {
        name: 'Ford',
        color: '#2d6a4f',
        y: 0.84
      }, {
        name: 'Apple',
        color: '#1b4332',
        y: 0.51
      }, {
        name: 'BMW',
        color: '#d8f3dc',
        y: 2.6
      }

  ]

  static readonly VENDOR_CHART = [
        {
        name: 'JOGINDER',
        y: 50.67,
        sliced: true,
        selected: true,
        color: '#dad7cd'
      },
       {
        name: '	SYNA',
        y: 4.23,
        color: '#a3b18a'
      },
      {
        name: 'NANDAN ',
        y: 14.50,
        color: '#588157'
      }, {
        name: 'GLORIOUS ENTERPRISES',
        y: 10.36,
        color: '#3a5a40'
      }, {
        name: '	ACME',
        y: 20.14,
        color: '#344e41'
      }
      ];

  static readonly DEPARTMENT_CHART = [
      { name: 'IT', y: 53.86, color:'#A4BE7B'},
      { name: 'HR', y: 21.97 , color:'#9DC08B'},
      { name: 'Finance', y: 15.52, color:'#609966' },
      { name: 'Purchase', y: 2.98, color:'#40513B' },
      { name: 'Sales', y: 1.90 , color:'#72c052'},
      {
        name: 'Other',
        y: 3.77,
        color:'#285430',
        dataLabels: {
          enabled: true
        }
      }
    ];

}

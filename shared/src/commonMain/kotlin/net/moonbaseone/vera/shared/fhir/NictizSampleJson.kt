package net.moonbaseone.vera.shared.fhir

/**
 * CC0 Nictiz examples, narrative HTML removed.
 * CarePlan: nictiz.fhir.nl.stu3.zib2017 2.4.0, example nl-core-careplan-01.
 * Appointments: nictiz.fhir.nl.stu3.eafspraak 1.0.6, examples eAfspraak-Appointment-01..05.
 * These are separate published examples, not one patient record.
 */
internal const val NICTIZ_SAMPLE_JSON = """
{
  "resourceType": "Bundle",
  "type": "collection",
  "entry": [
    {
      "resource": {
        "resourceType": "CarePlan",
        "id": "nl-core-careplan-01",
        "meta": {
          "profile": [
            "http://fhir.nl/fhir/StructureDefinition/nl-core-careplan"
          ]
        },
        "identifier": [
          {
            "system": "http://myexample.com/system/careplan",
            "value": "123456789"
          },
          {
            "system": "urn:oid:2.16.840.1.113883.2.4.3.11.999.7.6",
            "value": "15cf59bf-8fdf-11ec-5728-020000000000"
          }
        ],
        "status": "active",
        "intent": "plan",
        "subject": {
          "reference": "Patient/nl-core-patient-02",
          "display": "Paul XXX_Mesker"
        },
        "context": {
          "reference": "EpisodeOfCare/nl-core-episodeofcare-01",
          "display": "Gebroken been"
        },
        "period": {
          "start": "2019-02-06"
        },
        "author": [
          {
            "extension": [
              {
                "url": "http://nictiz.nl/fhir/StructureDefinition/practitionerrole-reference",
                "valueReference": {
                  "reference": "PractitionerRole/nl-core-practitionerrole-04",
                  "display": "Medisch specialisten, geriatrie"
                }
              }
            ],
            "reference": "Practitioner/nl-core-practitioner-04",
            "display": "Dirk de Vries"
          }
        ],
        "goal": [
          {
            "reference": "Goal/zib-treatmentobjective-01",
            "display": "Volledig herstel met betrekking tot het kunnen lopen"
          }
        ],
        "activity": [
          {
            "reference": {
              "reference": "ProcedureRequest/zib-procedurerequest-02",
              "display": "Aanvrager: Dr. J. Jansen"
            }
          },
          {
            "extension": [
              {
                "url": "http://nictiz.nl/fhir/StructureDefinition/Comment",
                "valueString": "De interventie verliep zeer soepel."
              }
            ],
            "outcomeReference": [
              {
                "reference": "Observation/zib-generalmeasurement-01",
                "display": "Health of the Nation Outcome Scale - summated: 7 score"
              }
            ],
            "detail": {
              "extension": [
                {
                  "url": "http://nictiz.nl/fhir/StructureDefinition/extension-medicaldevice",
                  "valueReference": {
                    "reference": "DeviceUseStatement/zib-wound-medicaldevice-01",
                    "display": "Verband"
                  }
                }
              ],
              "category": {
                "coding": [
                  {
                    "system": "http://snomed.info/sct",
                    "code": "9632001",
                    "display": "Nursing Procedure"
                  }
                ]
              },
              "code": {
                "coding": [
                  {
                    "system": "http://snomed.info/sct",
                    "code": "228567003",
                    "display": "ontspanningstechniek van Benson (regime/therapie)"
                  }
                ]
              },
              "reasonReference": [
                {
                  "reference": "Condition/zib-problem-09",
                  "display": "Gebroken Been"
                }
              ],
              "goal": [
                {
                  "reference": "Goal/zib-treatmentobjective-02",
                  "display": "Pijn verminderen"
                }
              ],
              "status": "completed",
              "scheduledTiming": {
                "repeat": {
                  "boundsPeriod": {
                    "start": "2019-02-06",
                    "end": "2019-02-09"
                  },
                  "frequency": 2,
                  "period": 1,
                  "periodUnit": "d"
                }
              }
            }
          }
        ]
      }
    },
    {
      "resource": {
        "resourceType": "Appointment",
        "id": "eafspraak-appointment-01",
        "meta": {
          "profile": [
            "http://nictiz.nl/fhir/StructureDefinition/eAfspraak-Appointment"
          ]
        },
        "identifier": [
          {
            "system": "http://example-xis.org/fhir/appointmentID",
            "value": "0000000001"
          }
        ],
        "status": "fulfilled",
        "specialty": [
          {
            "coding": [
              {
                "system": "urn:oid:2.16.840.1.113883.2.4.6.7",
                "code": "0303",
                "display": "Medisch specialisten, chirurgie"
              }
            ]
          }
        ],
        "description": "Poliklinische Controle Chirurgie",
        "start": "2018-01-01T09:00:00+01:00",
        "end": "2018-01-01T09:45:00+01:00",
        "participant": [
          {
            "actor": {
              "reference": "Patient/eafspraak-patient-01",
              "display": "Alex XXX_Verweij"
            },
            "status": "accepted"
          },
          {
            "actor": {
              "reference": "Practitioner/eafspraak-practitioner-01",
              "display": "A.F. Snijder"
            },
            "status": "accepted"
          },
          {
            "actor": {
              "reference": "Location/eafspraak-location-01",
              "display": "West vleugel"
            },
            "status": "accepted"
          }
        ]
      }
    },
    {
      "resource": {
        "resourceType": "Appointment",
        "id": "eafspraak-appointment-02",
        "meta": {
          "profile": [
            "http://nictiz.nl/fhir/StructureDefinition/eAfspraak-Appointment"
          ]
        },
        "extension": [
          {
            "url": "http://nictiz.nl/fhir/StructureDefinition/eAfspraak-Appointment-PatientInstructions",
            "valueString": "Sportschoenen mee"
          }
        ],
        "identifier": [
          {
            "system": "http://example-xis.org/fhir/appointmentID",
            "value": "0000000002"
          }
        ],
        "status": "booked",
        "specialty": [
          {
            "coding": [
              {
                "system": "urn:oid:2.16.840.1.113883.2.4.6.7",
                "code": "0408",
                "display": "Fysiotherapeuten, sportfysiotherapie"
              }
            ]
          }
        ],
        "appointmentType": {
          "coding": [
            {
              "system": "http://hl7.org/fhir/v3/ActCode",
              "code": "AMB",
              "display": "Ambulatory"
            }
          ]
        },
        "description": "Fysiotherapie Controle afspraak",
        "start": "2018-07-12T10:30:00+01:00",
        "end": "2018-07-12T11:00:00+01:00",
        "participant": [
          {
            "actor": {
              "reference": "Patient/eafspraak-patient-01",
              "display": "Alex XXX_Verweij"
            },
            "status": "accepted"
          },
          {
            "actor": {
              "reference": "Practitioner/eafspraak-practitioner-02",
              "display": "B. Kneder"
            },
            "status": "accepted"
          },
          {
            "actor": {
              "reference": "Location/eafspraak-location-03",
              "display": "Fysiotherapie Kneder"
            },
            "status": "accepted"
          }
        ]
      }
    },
    {
      "resource": {
        "resourceType": "Appointment",
        "id": "eafspraak-appointment-03",
        "meta": {
          "profile": [
            "http://nictiz.nl/fhir/StructureDefinition/eAfspraak-Appointment"
          ]
        },
        "extension": [
          {
            "url": "http://nictiz.nl/fhir/StructureDefinition/eAfspraak-Appointment-PatientInstructions",
            "valueString": "Nuchter"
          }
        ],
        "identifier": [
          {
            "system": "http://example-xis.org/fhir/appointmentID",
            "value": "0000000003"
          }
        ],
        "status": "booked",
        "specialty": [
          {
            "coding": [
              {
                "system": "urn:oid:2.16.840.1.113883.2.4.6.7",
                "code": "0360",
                "display": "Medisch specialisten, radiologie"
              }
            ]
          }
        ],
        "appointmentType": {
          "coding": [
            {
              "system": "http://hl7.org/fhir/v3/ActCode",
              "code": "AMB",
              "display": "Ambulatory"
            }
          ]
        },
        "description": "CT-scan",
        "start": "2018-06-20T09:30:00+01:00",
        "end": "2018-06-20T09:45:00+01:00",
        "participant": [
          {
            "actor": {
              "reference": "Patient/eafspraak-patient-01",
              "display": "Alex XXX_Verweij"
            },
            "status": "accepted"
          },
          {
            "actor": {
              "reference": "Practitioner/eafspraak-practitioner-03",
              "display": "F. Kiek"
            },
            "status": "accepted"
          },
          {
            "actor": {
              "reference": "Location/eafspraak-location-02",
              "display": "Oost vleugel"
            },
            "status": "accepted"
          }
        ]
      }
    },
    {
      "resource": {
        "resourceType": "Appointment",
        "id": "eafspraak-appointment-04",
        "meta": {
          "profile": [
            "http://nictiz.nl/fhir/StructureDefinition/eAfspraak-Appointment"
          ]
        },
        "identifier": [
          {
            "system": "http://example-ehr.nl/NamingSystem/appointmentId",
            "value": "112233"
          }
        ],
        "status": "booked",
        "appointmentType": {
          "coding": [
            {
              "system": "http://hl7.org/fhir/v3/ActCode",
              "code": "AMB",
              "display": "Ambulatory"
            }
          ]
        },
        "description": "Fysiotherapie Controle afspraak",
        "start": "2018-07-12T11:30:00+01:00",
        "end": "2018-07-12T11:40:00+01:00",
        "participant": [
          {
            "actor": {
              "reference": "Patient/nl-core-patient-01",
              "display": "Johan XXX_Helleman"
            },
            "status": "accepted"
          },
          {
            "actor": {
              "reference": "Location/eafspraak-location-01",
              "display": "West vleugel"
            },
            "status": "accepted"
          }
        ]
      }
    },
    {
      "resource": {
        "resourceType": "Appointment",
        "id": "eafspraak-appointment-05",
        "meta": {
          "profile": [
            "http://nictiz.nl/fhir/StructureDefinition/eAfspraak-Appointment"
          ]
        },
        "extension": [
          {
            "url": "http://nictiz.nl/fhir/StructureDefinition/eAfspraak-Appointment-PatientInstructions",
            "valueString": "Please park in P2; P1 is under construction"
          },
          {
            "url": "http://nictiz.nl/fhir/StructureDefinition/eAfspraak-Appointment-OnlineEditable",
            "extension": [
              {
                "url": "Indicator",
                "valueBoolean": true
              },
              {
                "url": "OnlineEditableUntil",
                "valueDateTime": "2017-12-31T10:00:00+01:00"
              }
            ]
          }
        ],
        "identifier": [
          {
            "system": "http://example-xis.org/fhir/appointmentID",
            "value": "0000000010"
          }
        ],
        "status": "booked",
        "serviceCategory": {
          "coding": [
            {
              "system": "http://hl7.org/fhir/service-category",
              "code": "27",
              "display": "Specialist Medical"
            }
          ]
        },
        "serviceType": [
          {
            "coding": [
              {
                "system": "http://hl7.org/fhir/service-type",
                "code": "276",
                "display": "Cardiovascular Disea"
              }
            ]
          }
        ],
        "specialty": [
          {
            "coding": [
              {
                "system": "http://fhir.nl/fhir/NamingSystem/uzi-rolcode",
                "code": "0320",
                "display": "Medisch specialisten, cardiologie"
              }
            ]
          }
        ],
        "appointmentType": {
          "coding": [
            {
              "system": "http://hl7.org/fhir/v2/0276",
              "code": "CHECKUP",
              "display": "A routine check-up, such as an annual physical"
            }
          ]
        },
        "description": "Controleafspraak Cardiologie",
        "start": "2018-01-01T10:00:00+01:00",
        "end": "2018-01-01T11:00:00+01:00",
        "minutesDuration": 60,
        "created": "2017-06-01T14:32:16+01:00",
        "comment": "Controleafspraak bij de cardiologie",
        "participant": [
          {
            "actor": {
              "reference": "Patient/nl-core-patient-03",
              "display": "Irma Jongeneel-de Haas"
            },
            "status": "accepted"
          },
          {
            "actor": {
              "reference": "Practitioner/nl-core-practitioner-01",
              "display": "Huisarts H. de Vries"
            },
            "status": "accepted"
          }
        ]
      }
    }
  ]
}
"""

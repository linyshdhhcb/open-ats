export const categories = {
  SOCIAL: ['社会招聘', 'Experienced'],
  CAMPUS: ['校园招聘', 'Graduates'],
  HOURLY: ['小时工', 'Hourly'],
  INTERN: ['实习', 'Internships'],
};
export const fields = {
  EDUCATION: ['教育经历', 'Education'],
  EXPERIENCE: ['工作经历', 'Experience'],
  PORTFOLIO: ['作品链接', 'Portfolio URL'],
};
export const periods = { MONTH: ['月', 'month'], YEAR: ['年', 'year'], HOUR: ['小时', 'hour'] };

export interface PublicationContent {
  title: string;
  englishTitle: string;
  description: string;
  englishDescription: string;
  location: string;
  category: keyof typeof categories;
  requiredFields: (keyof typeof fields)[];
  resumeOptional: boolean;
  disclosePay: boolean;
  minimum?: number;
  maximum?: number;
  currency: string;
  payPeriod: keyof typeof periods;
}

export interface Publication {
  publicationId: number;
  companyName: string;
  revisionNo: number;
  startsAt: string;
  endsAt: string;
  content: string;
}

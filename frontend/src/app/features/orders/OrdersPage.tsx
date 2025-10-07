import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation } from '@tanstack/react-query';
import { orderApi } from '../../services/orderApi';

const schema = z.object({
  clientId: z.string().uuid(),
  origin: z.string().min(1),
  destination: z.string().min(1),
  pickupWindowStart: z.string().min(1),
  pickupWindowEnd: z.string().min(1),
  cargoType: z.string().min(1),
  declaredValue: z.number().min(0.01),
  weight: z.number().min(0),
  volume: z.number().min(0),
  securityRequirements: z.string().optional()
});

type FormValues = z.infer<typeof schema>;

export const OrdersPage = () => {
  const [result, setResult] = useState<string | null>(null);
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors }
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: {
      clientId: '',
      origin: '',
      destination: '',
      pickupWindowStart: '',
      pickupWindowEnd: '',
      cargoType: '',
      declaredValue: 0,
      weight: 0,
      volume: 0,
      securityRequirements: ''
    }
  });

  const mutation = useMutation({
    mutationFn: orderApi.createOrder,
    onSuccess: (data) => {
      setResult(`Order ${data.id} created with status ${data.status}`);
      reset();
    },
    onError: (error: Error) => {
      setResult(error.message);
    }
  });

  const onSubmit = (values: FormValues) => {
    mutation.mutate({
      ...values,
      declaredValue: Number(values.declaredValue),
      weight: Number(values.weight),
      volume: Number(values.volume)
    });
  };

  return (
    <section className="space-y-6">
      <header>
        <h2 className="text-2xl font-semibold">Create High-Value Order</h2>
        <p className="text-sm text-slate-300">
          Capture the minimum required data to request a secure transportation service.
        </p>
      </header>
      <form className="grid gap-4 md:grid-cols-2" onSubmit={handleSubmit(onSubmit)}>
        <label className="flex flex-col gap-1 text-sm">
          <span>Client ID</span>
          <input className="rounded border border-slate-600 bg-slate-800 p-2 text-slate-100" {...register('clientId')} />
          {errors.clientId && <span className="text-xs text-red-400">{errors.clientId.message}</span>}
        </label>
        <label className="flex flex-col gap-1 text-sm">
          <span>Origin</span>
          <input className="rounded border border-slate-600 bg-slate-800 p-2 text-slate-100" {...register('origin')} />
          {errors.origin && <span className="text-xs text-red-400">{errors.origin.message}</span>}
        </label>
        <label className="flex flex-col gap-1 text-sm">
          <span>Destination</span>
          <input
            className="rounded border border-slate-600 bg-slate-800 p-2 text-slate-100"
            {...register('destination')}
          />
          {errors.destination && <span className="text-xs text-red-400">{errors.destination.message}</span>}
        </label>
        <label className="flex flex-col gap-1 text-sm">
          <span>Pickup Window Start</span>
          <input
            type="datetime-local"
            className="rounded border border-slate-600 bg-slate-800 p-2 text-slate-100"
            {...register('pickupWindowStart')}
          />
          {errors.pickupWindowStart && (
            <span className="text-xs text-red-400">{errors.pickupWindowStart.message}</span>
          )}
        </label>
        <label className="flex flex-col gap-1 text-sm">
          <span>Pickup Window End</span>
          <input
            type="datetime-local"
            className="rounded border border-slate-600 bg-slate-800 p-2 text-slate-100"
            {...register('pickupWindowEnd')}
          />
          {errors.pickupWindowEnd && <span className="text-xs text-red-400">{errors.pickupWindowEnd.message}</span>}
        </label>
        <label className="flex flex-col gap-1 text-sm">
          <span>Cargo Type</span>
          <input className="rounded border border-slate-600 bg-slate-800 p-2 text-slate-100" {...register('cargoType')} />
          {errors.cargoType && <span className="text-xs text-red-400">{errors.cargoType.message}</span>}
        </label>
        <label className="flex flex-col gap-1 text-sm">
          <span>Declared Value (USD)</span>
          <input
            type="number"
            step="0.01"
            className="rounded border border-slate-600 bg-slate-800 p-2 text-slate-100"
            {...register('declaredValue', { valueAsNumber: true })}
          />
          {errors.declaredValue && <span className="text-xs text-red-400">{errors.declaredValue.message}</span>}
        </label>
        <label className="flex flex-col gap-1 text-sm">
          <span>Weight (kg)</span>
          <input
            type="number"
            step="0.01"
            className="rounded border border-slate-600 bg-slate-800 p-2 text-slate-100"
            {...register('weight', { valueAsNumber: true })}
          />
          {errors.weight && <span className="text-xs text-red-400">{errors.weight.message}</span>}
        </label>
        <label className="flex flex-col gap-1 text-sm">
          <span>Volume (m³)</span>
          <input
            type="number"
            step="0.01"
            className="rounded border border-slate-600 bg-slate-800 p-2 text-slate-100"
            {...register('volume', { valueAsNumber: true })}
          />
          {errors.volume && <span className="text-xs text-red-400">{errors.volume.message}</span>}
        </label>
        <label className="md:col-span-2 flex flex-col gap-1 text-sm">
          <span>Security Requirements</span>
          <textarea
            className="rounded border border-slate-600 bg-slate-800 p-2 text-slate-100"
            rows={3}
            {...register('securityRequirements')}
          />
        </label>
        <div className="md:col-span-2 flex items-center gap-4">
          <button
            type="submit"
            className="rounded bg-emerald-500 px-4 py-2 text-sm font-semibold text-emerald-950"
            disabled={mutation.isPending}
          >
            {mutation.isPending ? 'Submitting…' : 'Submit order'}
          </button>
          {result && <span className="text-sm text-slate-200">{result}</span>}
        </div>
      </form>
    </section>
  );
};
